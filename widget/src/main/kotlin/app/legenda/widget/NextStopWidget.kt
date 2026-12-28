package app.legenda.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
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
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = unit.title,
                style = textStyle(WidgetColors.ink, 13.sp, FontWeight.Bold),
                maxLines = 1,
            )
            MetroStrip(MetroLogic.stopStates(progress.nextStep), stageColor)
            Text(text = stepLabel, style = textStyle(WidgetColors.inkMuted, 11.sp), maxLines = 1)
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
 * Six stations on a line. The line is one row of six cells, coloured in the stage colour up to the current
 * station; the stations are a second row of six cells laid over it. Every container has six children, well
 * under the limit of ten, and no weighted child sits inside another weighted row.
 */
@Composable
private fun MetroStrip(states: List<StopState>, stageColor: ColorProvider) {
    Box(
        modifier = GlanceModifier.fillMaxWidth().height(14.dp),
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
                    modifier = GlanceModifier.defaultWeight().height(14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val current = state == StopState.CURRENT
                    Box(
                        modifier = GlanceModifier
                            .size(if (current) 14.dp else 10.dp)
                            .cornerRadius(7.dp)
                            .background(if (state == StopState.TODO) WidgetColors.inkMuted else stageColor),
                    ) {}
                }
            }
        }
    }
}
