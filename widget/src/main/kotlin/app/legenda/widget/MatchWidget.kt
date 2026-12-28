package app.legenda.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text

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

@Composable
private fun MatchReady(state: WidgetState.Ready) {
    val context = LocalContext.current
    val progress = state.progress
    val activeToday = progress.activeToday
    val streak = progress.streak.count
    val mood = MatchLogic.mood(state.hour, activeToday, streak)
    val line = MatchLogic.line(state.hour, activeToday)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetColors.surface)
            .cornerRadius(6.dp)
            .padding(8.dp)
            .clickable(actionStartActivity(WidgetLinks.open(context, WidgetLinks.nextRoute(progress)))),
    ) {
        Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
            ArtImage(
                resId = if (activeToday) R.drawable.widget_match_lit else R.drawable.widget_match_unlit,
                description = context.getString(
                    if (activeToday) R.string.widget_match_lit_description else R.string.widget_match_unlit_description,
                ),
                modifier = GlanceModifier.size(18.dp),
            )
            Spacer(modifier = GlanceModifier.width(4.dp))
            Text(
                text = streak.toString(),
                style = textStyle(WidgetColors.ink, 16.sp, FontWeight.Bold),
                maxLines = 1,
            )
        }
        ArtImage(
            resId = voronResource(mood),
            description = context.getString(voronDescription(mood)),
            modifier = GlanceModifier.defaultWeight().fillMaxWidth(),
        )
        Text(
            text = context.getString(lineResource(line)),
            style = textStyle(WidgetColors.ink, 12.sp),
            maxLines = 3,
        )
    }
}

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
