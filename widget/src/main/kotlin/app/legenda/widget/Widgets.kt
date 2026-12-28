package app.legenda.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import app.legenda.core.data.AppGraph
import java.util.concurrent.TimeUnit

object Widgets {
    private const val REFRESH_WORK = "widget-refresh"
    private const val REFRESH_HOURS = 2L

    /** Refreshes the widgets after every progress change. Cheap on app start: no work is done here. */
    fun install(graph: AppGraph) {
        AppGraph.onProgressChanged = { context -> refresh(context) }
    }

    /** Keeps the periodic refresh, which also repairs the daily reminder. Safe to call on every widget render. */
    fun ensureRefreshScheduled(context: Context) {
        val request = PeriodicWorkRequestBuilder<WidgetRefreshWorker>(REFRESH_HOURS, TimeUnit.HOURS).build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(REFRESH_WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    /**
     * Updates every widget that is on a home screen. Providers without an instance are skipped. Pocket cards are
     * revalidated first, because a progress change can make the card on screen stale.
     */
    suspend fun refresh(context: Context) {
        val manager = GlanceAppWidgetManager(context)
        manager.getGlanceIds(PocketCardWidget::class.java).forEach { PocketActions.sync(context, it) }
        val widgets: List<GlanceAppWidget> = listOf(
            MatchWidget(),
            PocketCardWidget(),
            OrdersWidget(),
            NextStopWidget(),
        )
        for (widget in widgets) {
            if (manager.getGlanceIds(widget::class.java).isNotEmpty()) {
                widget.updateAll(context)
            }
        }
    }
}
