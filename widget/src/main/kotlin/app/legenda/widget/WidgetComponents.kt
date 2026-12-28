package app.legenda.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

internal fun textStyle(
    color: ColorProvider,
    size: TextUnit,
    weight: FontWeight = FontWeight.Normal,
): TextStyle = TextStyle(color = color, fontSize = size, fontWeight = weight)

/** A flat panel that opens the app on its start screen, used for the setup and failure states. */
@Composable
internal fun OpenAppPanel(message: String) {
    val context = LocalContext.current
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetColors.surface)
            .cornerRadius(6.dp)
            .padding(12.dp)
            .clickable(actionStartActivity(WidgetLinks.open(context, null))),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = message, style = textStyle(WidgetColors.ink, 14.sp))
    }
}

/**
 * A PressButton in miniature: a face over a 4dp darker edge, 48dp tall in total.
 * The edge is printed under the face, so the button reads as a pressable ink block.
 * The caller sets the width through [modifier]; the height comes from the two layers.
 */
@Composable
internal fun InkButton(
    text: String,
    action: Action,
    face: ColorProvider,
    edge: ColorProvider,
    textColor: ColorProvider,
    modifier: GlanceModifier = GlanceModifier,
) {
    Column(modifier = modifier.clickable(action)) {
        Box(
            modifier = GlanceModifier.fillMaxWidth().height(44.dp).background(face).cornerRadius(6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = text, style = textStyle(textColor, 14.sp, FontWeight.Bold), maxLines = 1)
        }
        Box(modifier = GlanceModifier.fillMaxWidth().height(4.dp).background(edge)) {}
    }
}

@Composable
internal fun ArtImage(resId: Int, description: String, modifier: GlanceModifier = GlanceModifier) {
    Image(
        provider = ImageProvider(resId),
        contentDescription = description,
        modifier = modifier,
        contentScale = ContentScale.Fit,
    )
}
