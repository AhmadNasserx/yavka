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
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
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
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import app.legenda.core.engine.nav.Route
import app.legenda.core.engine.progress.DailyOrder

class OrdersWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(DpSize(250.dp, 110.dp), DpSize(250.dp, 180.dp)),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        Widgets.ensureRefreshScheduled(context)
        val initial = loadWidgetState(context)
        provideContent { OrdersLive(initial) }
    }
}

class OrdersWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = OrdersWidget()
}

@Composable
private fun OrdersLive(initial: WidgetState) {
    OrdersContent(rememberWidgetState(initial))
}

@Composable
internal fun OrdersContent(state: WidgetState) {
    val context = LocalContext.current
    when (state) {
        WidgetState.NotOnboarded -> OpenAppPanel(context.getString(R.string.widget_open_to_start))
        WidgetState.Unavailable -> OpenAppPanel(context.getString(R.string.widget_unavailable))
        is WidgetState.Ready -> OrdersReady(state)
    }
}

@Composable
private fun OrdersReady(state: WidgetState.Ready) {
    val context = LocalContext.current
    val expanded = LocalSize.current.height >= 150.dp
    val xpLine = context.getString(R.string.widget_xp_today, state.progress.todayXp, state.settings.dailyGoalXp)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetColors.surface)
            .cornerRadius(6.dp)
            .padding(8.dp)
            .clickable(actionStartActivity(WidgetLinks.open(context, Route.Main()))),
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            Text(
                text = context.getString(R.string.widget_orders_title),
                style = textStyle(WidgetColors.ink, 13.sp, FontWeight.Bold),
                maxLines = 1,
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(text = xpLine, style = textStyle(WidgetColors.inkMuted, 12.sp), maxLines = 1)
        }
        state.progress.orders.forEach { order ->
            if (expanded) {
                ExpandedOrderRow(context, order, GlanceModifier.defaultWeight())
            } else {
                CompactOrderRow(context, order)
            }
        }
    }
}

/** The title takes the free width and truncates; the bar and the count keep their places. */
@Composable
private fun CompactOrderRow(context: Context, order: DailyOrder) {
    Row(
        modifier = GlanceModifier.fillMaxWidth().height(22.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        Text(
            text = order.title,
            style = textStyle(WidgetColors.ink, 12.sp),
            modifier = GlanceModifier.defaultWeight(),
            maxLines = 1,
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        LinearProgressIndicator(
            progress = fraction(order),
            modifier = GlanceModifier.width(44.dp).height(6.dp),
            color = WidgetColors.mustard,
            backgroundColor = WidgetColors.line,
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        Text(text = countLabel(context, order), style = countStyle(order), maxLines = 1)
    }
}

/** One order in its share of the height. Spacers above and below centre it in that share. */
@Composable
private fun ExpandedOrderRow(context: Context, order: DailyOrder, modifier: GlanceModifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Spacer(modifier = GlanceModifier.defaultWeight())
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            Text(
                text = order.title,
                style = textStyle(WidgetColors.ink, 14.sp),
                modifier = GlanceModifier.defaultWeight(),
                maxLines = 1,
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            Text(text = countLabel(context, order), style = countStyle(order), maxLines = 1)
        }
        Spacer(modifier = GlanceModifier.height(4.dp))
        LinearProgressIndicator(
            progress = fraction(order),
            modifier = GlanceModifier.fillMaxWidth().height(8.dp),
            color = WidgetColors.mustard,
            backgroundColor = WidgetColors.line,
        )
        Spacer(modifier = GlanceModifier.defaultWeight())
    }
}

private fun fraction(order: DailyOrder): Float =
    (order.progress.toFloat() / order.target.coerceAtLeast(1)).coerceIn(0f, 1f)

private fun countLabel(context: Context, order: DailyOrder): String =
    if (order.done) {
        context.getString(R.string.widget_order_done)
    } else {
        context.getString(R.string.widget_order_progress, order.progress, order.target)
    }

private fun countStyle(order: DailyOrder) = textStyle(
    if (order.done) WidgetColors.good else WidgetColors.inkMuted,
    12.sp,
    if (order.done) FontWeight.Bold else FontWeight.Normal,
)
