package app.legenda.core.design

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight

internal actual fun rubikFont(weight: Int, value: FontWeight): Font = Font(
    resId = R.font.rubik,
    weight = value,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

internal actual fun oswaldFont(): Font = Font(
    resId = R.font.oswald,
    weight = FontWeight.SemiBold,
    variationSettings = FontVariation.Settings(FontVariation.weight(600)),
)

internal actual fun marckScriptFont(): Font = Font(resId = R.font.marck_script)
