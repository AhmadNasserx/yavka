package app.legenda

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.legenda.core.data.AppGraph
import app.legenda.core.design.LegendaTheme
import app.legenda.core.engine.nav.Route
import app.legenda.nav.LegendaNavHost
import kotlinx.serialization.json.Json

class MainActivity : ComponentActivity() {

    private val root: RootViewModel by viewModels {
        viewModelFactory {
            initializer { RootViewModel(AppGraph.get(applicationContext)) }
        }
    }

    /** A route from a widget deep link, navigated to once the NavHost exists. */
    private var incomingRoute by mutableStateOf<Route?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        splash.setKeepOnScreenCondition { root.settings.value == null }
        incomingRoute = intent.routeExtra()

        setContent {
            val settings by root.settings.collectAsStateWithLifecycle()
            val current = settings ?: return@setContent
            LegendaTheme(dark = darkTheme(current.theme)) {
                LegendaNavHost(
                    startRoute = if (current.onboarded) Route.Main() else Route.Onboarding,
                    incomingRoute = incomingRoute,
                    onRouteConsumed = { incomingRoute = null },
                )
            }
        }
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
