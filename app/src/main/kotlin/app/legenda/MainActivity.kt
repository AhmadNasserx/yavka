package app.legenda

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.legenda.core.audio.Audio
import app.legenda.core.data.AppGraph
import app.legenda.core.design.LegendaTheme
import app.legenda.core.design.LocalShowPronunciation
import app.legenda.core.design.LocalShowStress
import app.legenda.core.engine.nav.Route
import app.legenda.nav.LegendaNavHost
import app.legenda.widget.Reminders
import kotlinx.serialization.json.Json

class MainActivity : ComponentActivity() {

    private val root: RootViewModel by viewModels {
        viewModelFactory {
            initializer { RootViewModel(AppGraph.get(applicationContext)) }
        }
    }

    private val audio: Audio by lazy { Audio.get(applicationContext) }

    /** A route from a widget deep link, navigated to once the NavHost exists. */
    private var incomingRoute by mutableStateOf<Route?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        splash.setKeepOnScreenCondition { root.settings.value == null }
        // After a rotation the back stack already holds the route the widget asked for.
        if (savedInstanceState == null) incomingRoute = intent.routeExtra()

        setContent {
            val settings by root.settings.collectAsStateWithLifecycle()
            val current = settings ?: return@setContent
            val dark = darkTheme(current.theme)
            LaunchedEffect(dark) { matchSystemBars(dark) }
            LaunchedEffect(current.sounds, current.haptics, current.speechRate) {
                audio.soundsOn = current.sounds
                audio.hapticsOn = current.haptics
                audio.baseRate = current.speechRate
            }
            LaunchedEffect(current.onboarded, current.remindersOn, current.reminderHour) {
                Reminders.schedule(applicationContext, current)
            }
            // Onboarding navigates away itself, so the start stays what it was when the app opened.
            val startRoute = remember { if (current.onboarded) Route.Main() else Route.Onboarding }
            LegendaTheme(dark = dark) {
                CompositionLocalProvider(
                    LocalShowStress provides current.stressMarks,
                    LocalShowPronunciation provides current.pronunciation,
                ) {
                    LegendaNavHost(
                        startRoute = startRoute,
                        incomingRoute = incomingRoute.takeIf { current.onboarded },
                        onRouteConsumed = { incomingRoute = null },
                    )
                }
            }
        }
    }

    /** A voice may have been installed while the app was away. */
    override fun onResume() {
        super.onResume()
        audio.refresh()
    }

    /** The status and navigation icons follow the theme chosen in the app, not only the system one. */
    private fun matchSystemBars(dark: Boolean) {
        val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        incomingRoute = intent.routeExtra()
    }

    private fun Intent.routeExtra(): Route? {
        val encoded = getStringExtra(EXTRA_ROUTE) ?: return null
        return runCatching { RouteJson.decodeFromString(Route.serializer(), encoded) }.getOrNull()
    }

    companion object {
        const val EXTRA_ROUTE = "route"
        private val RouteJson = Json { ignoreUnknownKeys = true }
    }
}

@Composable
private fun darkTheme(theme: String): Boolean = when (theme) {
    "dark" -> true
    "light" -> false
    else -> isSystemInDarkTheme()
}
