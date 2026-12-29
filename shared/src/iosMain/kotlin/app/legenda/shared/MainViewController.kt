package app.legenda.shared

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.ComposeUIViewController
import app.legenda.core.design.Lg
import app.legenda.core.design.LegendaTheme
import app.legenda.core.design.Screen
import app.legenda.core.engine.model.LegendPack
import app.legenda.feature.home.CoverScreen
import app.legenda.feature.home.logic.IdentityDeal
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.serialization.json.Json
import platform.Foundation.NSBundle
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.stringWithContentsOfFile
import platform.UIKit.UIViewController

/** Entry point called from Swift as `MainViewControllerKt.MainViewController()`. */
fun MainViewController(): UIViewController = ComposeUIViewController {
    LegendaTheme(dark = isSystemInDarkTheme()) {
        when (val loaded = remember { loadLegend() }) {
            is LegendLoad.Ready -> CoverFlow(pack = loaded.pack)
            is LegendLoad.Failed -> LegendError(message = loaded.message)
        }
    }
}

@Composable
private fun CoverFlow(pack: LegendPack) {
    var chosen by remember { mutableStateOf<IdentityDeal?>(null) }
    val deal = chosen
    if (deal == null) {
        CoverScreen(pack = pack, onDone = { chosen = it })
    } else {
        CoverChosen(pack = pack, deal = deal, onChooseAgain = { chosen = null })
    }
}

@Composable
private fun LegendError(message: String) {
    Screen(title = null, onBack = null) { padding ->
        Box(modifier = Modifier.padding(padding).padding(horizontal = Lg.space.gutter)) {
            Text(text = message, style = Lg.type.body, color = Lg.colors.ink)
        }
    }
}

private sealed interface LegendLoad {
    data class Ready(val pack: LegendPack) : LegendLoad
    data class Failed(val message: String) : LegendLoad
}

private val legendJson = Json { ignoreUnknownKeys = true }

/** Reads legend.json from the root of the app bundle once. Any failure becomes a message, never a crash. */
@OptIn(ExperimentalForeignApi::class)
private fun loadLegend(): LegendLoad {
    val path = NSBundle.mainBundle.pathForResource(name = "legend", ofType = "json")
        ?: return LegendLoad.Failed("The legend file is missing from the app. Reinstall the app.")
    val text = NSString.stringWithContentsOfFile(path, encoding = NSUTF8StringEncoding, error = null)
        ?: return LegendLoad.Failed("The legend file could not be read.")
    return runCatching { LegendLoad.Ready(legendJson.decodeFromString<LegendPack>(text.toString())) }
        .getOrElse { LegendLoad.Failed("The legend file is damaged. Reinstall the app.") }
}
