package app.legenda.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.unit.ColorProvider
import app.legenda.core.engine.model.UnitSummary

class NextStopWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(DpSize(250.dp, 56.dp), DpSize(250.dp, 110.dp)),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        Widgets.ensureRefreshScheduled(context)
        val initial = loadWidgetState(context)
        provideContent { NextStopLive(initial) }
    }
}

class NextStopWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NextStopWidget()
}

@Composable
private fun NextStopLive(initial: WidgetState) {
    NextStopContent(rememberWidgetState(initial))
}

@Composable
internal fun NextStopContent(state: WidgetState) {
    val context = LocalContext.current
    when (state) {
        WidgetState.NotOnboarded -> OpenAppPanel(context.getString(R.string.widget_open_to_start))
        WidgetState.Unavailable -> OpenAppPanel(context.getString(R.string.widget_unavailable))
        is WidgetState.Ready -> {
            val unit = state.index.stages
                .flatMap { it.units }
                .firstOrNull { it.id == state.progress.currentUnitId }
            if (unit == null) {
                OpenAppPanel(context.getString(R.string.widget_open_to_start))
            } else {
                NextStopReady(state, unit)
            }
        }
    }
}

@Composable
private fun NextStopReady(state: WidgetState.Ready, unit: UnitSummary) {
    val context = LocalContext.current
    val progress = state.progress
    val expanded = LocalSize.current.height >= 90.dp
    val compact = !expanded
    val stageColor = WidgetColors.stage(unit.stage)
    val stepLabel = context.getString(
        R.string.widget_step,
        MetroLogic.stepNumber(progress.nextStep),
        MetroLogic.stepCount,
    )

    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetColors.surface)
            .cornerRadius(6.dp)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = unit.title,
                style = textStyle(WidgetColors.ink, fitSp(if (expanded) 18f else 13f, compact), FontWeight.Bold),
                maxLines = 1,
            )
            MetroStrip(MetroLogic.stopStates(progress.nextStep), stageColor, compact)
            Text(text = stepLabel, style = textStyle(WidgetColors.inkMuted, fitSp(12f, compact)), maxLines = 1)
        }
        Spacer(modifier = GlanceModifier.width(8.dp))
        InkButton(
            text = context.getString(R.string.widget_continue),
            action = actionStartActivity(WidgetLinks.open(context, WidgetLinks.nextRoute(progress))),
            face = WidgetColors.primary,
            edge = WidgetColors.primaryEdge,
            textColor = WidgetColors.onPrimary,
            modifier = GlanceModifier.width(96.dp),
        )
    }
}

/**
 * Six round stations on a line. The line is one row of six cells, in the stage colour up to the current station;
 * the stations are a second row of six cells laid over it. Passed stations and the current one take the stage
 * colour, the current one is larger with a paper centre, and the rest are muted. Every container has six
 * children, well under the limit of ten.
 */
@Composable
private fun MetroStrip(states: List<StopState>, stageColor: ColorProvider, compact: Boolean) {
    val height = if (compact) 12.dp else 16.dp
    Box(
        modifier = GlanceModifier.fillMaxWidth().height(height),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth().height(4.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            states.forEach { state ->
                Box(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .height(4.dp)
                        .background(if (state == StopState.TODO) WidgetColors.line else stageColor),
                ) {}
            }
        }
        Row(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            states.forEach { state ->
                Box(
                    modifier = GlanceModifier.defaultWeight().height(height),
                    contentAlignment = Alignment.Center,
                ) {
                    Station(state, stageColor, compact)
                }
            }
        }
    }
}

@Composable
private fun Station(state: StopState, stageColor: ColorProvider, compact: Boolean) {
    val context = LocalContext.current
    val dot = if (compact) 8.dp else 10.dp
    val current = if (compact) 10.dp else 16.dp
    when (state) {
        StopState.DONE -> ArtImage(
            resId = R.drawable.widget_station_dot,
            description = null,
            modifier = GlanceModifier.size(dot),
            tint = stageColor,
        )
        StopState.CURRENT -> Box(modifier = GlanceModifier.size(current), contentAlignment = Alignment.Center) {
            ArtImage(
                resId = R.drawable.widget_station_dot,
                description = context.getString(R.string.widget_step_current),
                modifier = GlanceModifier.fillMaxSize(),
                tint = stageColor,
            )
            ArtImage(
                resId = R.drawable.widget_station_dot,
                description = null,
                modifier = GlanceModifier.size(current / 2.5f),
                tint = WidgetColors.paper,
            )
        }
        StopState.TODO -> ArtImage(
            resId = R.drawable.widget_station_dot,
            description = null,
            modifier = GlanceModifier.size(dot),
            tint = WidgetColors.inkMuted,
        )
    }
}
