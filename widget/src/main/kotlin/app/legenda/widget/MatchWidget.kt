package app.legenda.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.unit.ColorProvider

class MatchWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(DpSize(110.dp, 110.dp), DpSize(180.dp, 180.dp)),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        Widgets.ensureRefreshScheduled(context)
        val initial = loadWidgetState(context)
        provideContent { MatchLive(initial) }
    }
}

class MatchWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MatchWidget()
}

@Composable
private fun MatchLive(initial: WidgetState) {
    MatchContent(rememberWidgetState(initial))
}

@Composable
internal fun MatchContent(state: WidgetState) {
    val context = LocalContext.current
    when (state) {
        WidgetState.NotOnboarded -> OpenAppPanel(context.getString(R.string.widget_open_to_start))
        WidgetState.Unavailable -> OpenAppPanel(context.getString(R.string.widget_unavailable))
        is WidgetState.Ready -> MatchReady(state)
    }
}

/**
 * Two rows with no overlap. The top row has the streak (match over number) on the rays, and the medallion on
 * the right, sized from the height. The line sits below it in at most two lines. Red ground by default; mustard
 * once today is done, with ink in place of paper.
 */
@Composable
private fun MatchReady(state: WidgetState.Ready) {
    val context = LocalContext.current
    val progress = state.progress
    val activeToday = progress.activeToday
    val streak = progress.streak.count
    val mood = MatchLogic.mood(state.hour, activeToday, streak)
    val line = MatchLogic.line(state.hour, activeToday)
    val height = LocalSize.current.height
    val compact = height < 120.dp
    val expanded = height >= 150.dp
    val disc = height * 0.54f
    val ground = if (activeToday) R.drawable.widget_rays_mustard else R.drawable.widget_rays_poster
    val ink: ColorProvider = if (activeToday) WidgetColors.onMustard else WidgetColors.onPoster
    val lineDescription = context.getString(lineDescriptionResource(line))

    Poster(
        ground = ground,
        modifier = GlanceModifier.clickable(actionStartActivity(WidgetLinks.open(context, WidgetLinks.nextRoute(progress)))),
    ) {
        Column(modifier = GlanceModifier.fillMaxSize().padding(6.dp)) {
            Row(
                modifier = GlanceModifier.defaultWeight().fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically,
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    ArtImage(
                        resId = if (activeToday) R.drawable.widget_match_lit else R.drawable.widget_match_unlit,
                        description = context.getString(
                            if (activeToday) R.string.widget_match_lit_description else R.string.widget_match_unlit_description,
                        ),
                        modifier = GlanceModifier.size(if (expanded) 36.dp else if (compact) 22.dp else 26.dp),
                    )
                    Text(
                        text = streak.toString(),
                        style = textStyle(ink, fitSp(if (expanded) 40f else 28f, compact), FontWeight.Bold),
                        maxLines = 1,
                    )
                }
                Box(modifier = GlanceModifier.size(disc), contentAlignment = Alignment.Center) {
                    ArtImage(R.drawable.widget_paper_disc, null, GlanceModifier.fillMaxSize())
                    ArtImage(
                        resId = voronResource(mood),
                        description = context.getString(voronDescription(mood)),
                        modifier = GlanceModifier.fillMaxSize().padding(disc * VORON_INSET),
                    )
                }
            }
            Text(
                text = context.getString(lineResource(line)),
                style = textStyle(ink, fitSp(if (expanded) 14f else 12f, compact), FontWeight.Bold),
                modifier = GlanceModifier.semantics { contentDescription = lineDescription },
                maxLines = 2,
            )
        }
    }
}

/** Voron fills 85 percent of the disc, so each side inset is 7.5 percent of the disc. */
private const val VORON_INSET = 0.075f

private fun voronResource(mood: VoronMood): Int = when (mood) {
    VoronMood.ASLEEP -> R.drawable.voron_asleep
    VoronMood.GLAD -> R.drawable.voron_glad
    VoronMood.ALERT -> R.drawable.voron_alert
    VoronMood.IDLE -> R.drawable.voron_idle
}

private fun voronDescription(mood: VoronMood): Int = when (mood) {
    VoronMood.ASLEEP -> R.string.widget_voron_asleep
    VoronMood.GLAD -> R.string.widget_voron_glad
    VoronMood.ALERT -> R.string.widget_voron_alert
    VoronMood.IDLE -> R.string.widget_voron_idle
}

private fun lineResource(line: MatchLine): Int = when (line) {
    MatchLine.DONE -> R.string.widget_match_done
    MatchLine.FEW_MINUTES -> R.string.widget_match_few_minutes
    MatchLine.EVENING -> R.string.widget_match_evening
}

private fun lineDescriptionResource(line: MatchLine): Int = when (line) {
    MatchLine.DONE -> R.string.widget_match_done_description
    MatchLine.FEW_MINUTES -> R.string.widget_match_few_minutes_description
    MatchLine.EVENING -> R.string.widget_match_evening_description
}
