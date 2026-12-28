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
import androidx.glance.layout.size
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

/**
 * A stage-4 blue band with the title and today's XP as a bold numeral, then the orders. The rows share the
 * height that is left, so they stay evenly spaced at every size.
 */
@Composable
private fun OrdersReady(state: WidgetState.Ready) {
    val context = LocalContext.current

    val compact = LocalSize.current.height < 120.dp
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetColors.surface)
            .cornerRadius(6.dp)
            .clickable(actionStartActivity(WidgetLinks.open(context, Route.Main()))),
    ) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(30.dp)
                .background(WidgetColors.band)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            Text(
                text = context.getString(R.string.widget_orders_title),
                style = textStyle(WidgetColors.onBand, fitSp(13f, compact), FontWeight.Bold),
                modifier = GlanceModifier.defaultWeight(),
                maxLines = 1,
            )
            Text(
                text = context.getString(R.string.widget_xp_label),
                style = textStyle(WidgetColors.onBand, fitSp(11f, compact)),
                maxLines = 1,
            )
            Spacer(modifier = GlanceModifier.width(4.dp))
            Text(
                text = state.progress.todayXp.toString(),
                style = textStyle(WidgetColors.onBand, fitSp(16f, compact), FontWeight.Bold),
                maxLines = 1,
            )
            Spacer(modifier = GlanceModifier.width(4.dp))
            Text(
                text = context.getString(R.string.widget_xp_goal, state.settings.dailyGoalXp),
                style = textStyle(WidgetColors.onBand, fitSp(11f, compact)),
                maxLines = 1,
            )
        }
        Column(
            modifier = GlanceModifier
                .defaultWeight()
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 2.dp),
        ) {
            state.progress.orders.forEach { order ->
                if (compact) {
                    OrderRow(context, order, GlanceModifier.defaultWeight(), compact)
                } else {
                    LargeOrder(context, order, GlanceModifier.defaultWeight())
                }
            }
        }
    }
}

/**
 * One order in the large layout: the title and count on one row, and a full-width strip below. Each order takes an
 * equal share of the height, and its content is centred in that share.
 */
@Composable
private fun LargeOrder(context: Context, order: DailyOrder, modifier: GlanceModifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Spacer(modifier = GlanceModifier.defaultWeight())
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            if (order.done) {
                ArtImage(
                    resId = R.drawable.widget_check,
                    description = context.getString(R.string.widget_order_done),
                    modifier = GlanceModifier.size(16.dp),
                    tint = WidgetColors.good,
                )
                Spacer(modifier = GlanceModifier.width(4.dp))
            }
            Text(
                text = order.title,
                style = textStyle(WidgetColors.ink, 15.sp),
                modifier = GlanceModifier.defaultWeight(),
                maxLines = 1,
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            Text(text = countLabel(context, order), style = countStyle(order, false), maxLines = 1)
        }
        Spacer(modifier = GlanceModifier.height(5.dp))
        LinearProgressIndicator(
            progress = fraction(order),
            modifier = GlanceModifier.fillMaxWidth().height(10.dp),
            color = WidgetColors.mustard,
            backgroundColor = WidgetColors.line,
        )
        Spacer(modifier = GlanceModifier.defaultWeight())
    }
}

/** One order in the compact layout: a check when done, the title, a fixed bar and the count. The title takes the free width. */
@Composable
private fun OrderRow(context: Context, order: DailyOrder, modifier: GlanceModifier, compact: Boolean) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        if (order.done) {
            ArtImage(
                resId = R.drawable.widget_check,
                description = context.getString(R.string.widget_order_done),
                modifier = GlanceModifier.size(14.dp),
                tint = WidgetColors.good,
            )
            Spacer(modifier = GlanceModifier.width(4.dp))
        }
        Text(
            text = order.title,
            style = textStyle(WidgetColors.ink, fitSp(13f, compact)),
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
        Text(text = countLabel(context, order), style = countStyle(order, compact), maxLines = 1)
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

@Composable
private fun countStyle(order: DailyOrder, compact: Boolean) = textStyle(
    if (order.done) WidgetColors.good else WidgetColors.inkMuted,
    fitSp(12f, compact),
    if (order.done) FontWeight.Bold else FontWeight.Normal,
)
