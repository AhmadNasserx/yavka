package app.legenda.core.design

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font as bundledFont
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSBundle
import platform.Foundation.NSData
import platform.Foundation.dataWithContentsOfFile
import platform.posix.memcpy

private val rubikData: ByteArray by lazy { readBundledFont("rubik") }
private val oswaldData: ByteArray by lazy { readBundledFont("oswald") }
private val marckScriptData: ByteArray by lazy { readBundledFont("marck_script") }

internal actual fun rubikFont(weight: Int, value: FontWeight): Font = bundledFont(
    identity = "rubik-$weight",
    data = rubikData,
    weight = value,
    style = FontStyle.Normal,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

internal actual fun oswaldFont(): Font = bundledFont(
    identity = "oswald",
    data = oswaldData,
    weight = FontWeight.SemiBold,
    style = FontStyle.Normal,
    variationSettings = FontVariation.Settings(FontVariation.weight(600)),
)

internal actual fun marckScriptFont(): Font = bundledFont(
    identity = "marck_script",
    data = marckScriptData,
    weight = FontWeight.Normal,
    style = FontStyle.Normal,
    variationSettings = FontVariation.Settings(),
)

@OptIn(ExperimentalForeignApi::class)
private fun readBundledFont(name: String): ByteArray {
    val path = NSBundle.mainBundle.pathForResource(name, "ttf")
        ?: error("Font file $name.ttf is missing from the app bundle")
    val data = NSData.dataWithContentsOfFile(path)
        ?: error("Font file $name.ttf could not be read")
    return ByteArray(data.length.toInt()).also { bytes ->
        bytes.usePinned { pinned -> memcpy(pinned.addressOf(0), data.bytes, data.length) }
    }
}
