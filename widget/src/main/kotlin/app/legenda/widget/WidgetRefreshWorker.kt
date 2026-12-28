package app.legenda.widget

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import app.legenda.core.data.AppGraph
import kotlinx.coroutines.flow.first

internal class WidgetRefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): ListenableWorker.Result {
        val context = applicationContext
        Widgets.refresh(context)
        Reminders.schedule(context, AppGraph.get(context).settings.settings.first())
        return ListenableWorker.Result.success()
    }
}
