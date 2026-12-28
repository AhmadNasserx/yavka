package app.legenda.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

/**
 * A text size in sp. In the smallest layouts the system font scale is divided out, so the printed size stays
 * what the layout was built for and larger system text cannot push a line past the widget. Larger layouts
 * keep the size as given, so they still follow the user's text size.
 */
@Composable
internal fun fitSp(value: Float, compact: Boolean): TextUnit {
    val scale = LocalContext.current.resources.configuration.fontScale.coerceAtLeast(1f)
    return if (compact) (value / scale).sp else value.sp
}

internal fun textStyle(
    color: ColorProvider,
    size: TextUnit,
    weight: FontWeight = FontWeight.Normal,
    align: TextAlign = TextAlign.Start,
): TextStyle = TextStyle(color = color, fontSize = size, fontWeight = weight, textAlign = align)

/** A picture with an optional colour filter. The filter recolours a vector by role, so no colour is baked in. */
@Composable
internal fun ArtImage(
    resId: Int,
    description: String?,
    modifier: GlanceModifier = GlanceModifier,
    scale: ContentScale = ContentScale.Fit,
    tint: ColorProvider? = null,
) {
    Image(
        provider = ImageProvider(resId),
        contentDescription = description,
        modifier = modifier,
        contentScale = scale,
        colorFilter = tint?.let { ColorFilter.tint(it) },
    )
}

/** A poster: flat printed rays under the content, filling the widget edge to edge. */
@Composable
internal fun Poster(ground: Int, modifier: GlanceModifier = GlanceModifier, content: @Composable () -> Unit) {
    Box(modifier = modifier.fillMaxSize().cornerRadius(6.dp)) {
        ArtImage(ground, null, GlanceModifier.fillMaxSize(), ContentScale.Crop)
        content()
    }
}

/** Voron on a paper disc with a mustard rim, for any coloured ground. */
@Composable
internal fun Medallion(voron: Int, voronDescription: String, modifier: GlanceModifier = GlanceModifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        ArtImage(R.drawable.widget_paper_disc, null, GlanceModifier.fillMaxSize())
        ArtImage(voron, voronDescription, GlanceModifier.fillMaxSize().padding(10.dp))
    }
}

/**
 * A PressButton in miniature: a face over a 4dp darker edge, 48dp tall in total.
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
            Text(text = text, style = textStyle(textColor, 15.sp, FontWeight.Bold, TextAlign.Center), maxLines = 1)
        }
        Box(modifier = GlanceModifier.fillMaxWidth().height(4.dp).background(edge)) {}
    }
}

/**
 * The panel for the setup and failure states: Voron with the text. The button appears only when the widget
 * is large enough; on the smallest sizes Voron and the text alone, and the whole panel opens the app.
 */
@Composable
internal fun OpenAppPanel(message: String) {
    val context = LocalContext.current
    val height = LocalSize.current.height
    val voronDescription = context.getString(R.string.widget_voron_idle)
    Poster(
        ground = R.drawable.widget_rays_poster,
        modifier = GlanceModifier.clickable(actionStartActivity(WidgetLinks.open(context, null))),
    ) {
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(10.dp),
            horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
        ) {
            if (height >= 80.dp) {
                Medallion(
                    voron = R.drawable.voron_idle,
                    voronDescription = voronDescription,
                    modifier = GlanceModifier.defaultWeight().fillMaxWidth(),
                )
            }
            Text(
                text = message,
                style = textStyle(WidgetColors.onPoster, fitSp(if (height < 120.dp) 12f else 14f, height < 120.dp), FontWeight.Bold, TextAlign.Center),
                maxLines = 3,
            )
            if (height >= 150.dp) {
                Spacer(modifier = GlanceModifier.height(8.dp))
                InkButton(
                    text = context.getString(R.string.widget_open),
                    action = actionStartActivity(WidgetLinks.open(context, null)),
                    face = WidgetColors.primary,
                    edge = WidgetColors.primaryEdge,
                    textColor = WidgetColors.onPrimary,
                    modifier = GlanceModifier.fillMaxWidth(),
                )
            }
        }
    }
}
