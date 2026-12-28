package app.legenda.widget

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import app.legenda.core.data.AppGraph
import app.legenda.core.data.ProgressState
import app.legenda.core.engine.nav.Route
import app.legenda.core.engine.session.SessionKind
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

internal class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): ListenableWorker.Result = try {
        deliver()
        ListenableWorker.Result.success()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        ListenableWorker.Result.retry()
    }

    private suspend fun deliver() {
        val context = applicationContext
        val graph = AppGraph.get(context)
        val store = ReminderStore(context)
        store.setPending(null)
        val settings = graph.settings.settings.first()
        if (!settings.onboarded || !settings.remindersOn) return

        val today = graph.days.today()
        if (store.handledDay() != today) {
            store.markHandled(today)
            val progress = graph.progress.state.first()
            if (!progress.activeToday && canNotify(context)) {
                notify(context, progress, today)
            }
        }
        Reminders.schedule(context, settings, ExistingWorkPolicy.APPEND_OR_REPLACE)
    }

    @SuppressLint("MissingPermission")
    private fun notify(context: Context, progress: ProgressState, today: Long) {
        val lines = context.resources.getStringArray(R.array.widget_reminder_lines)
        val (text, route) = when (val message = ReminderCopy.choose(progress.dueCount, today, lines.size)) {
            is ReminderMessage.Due -> context.getString(R.string.widget_reminder_due, message.count) to
                Route.Session(SessionKind.REVIEW)
            is ReminderMessage.Line -> lines[message.index] to WidgetLinks.nextRoute(progress)
        }
        ensureChannel(context)
        val pending = PendingIntent.getActivity(
            context,
            route.hashCode(),
            WidgetLinks.open(context, route),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.widget_ic_notification)
            .setContentTitle(context.getString(R.string.widget_app_name))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    private fun canNotify(context: Context): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun ensureChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.widget_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        )
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private companion object {
        const val CHANNEL_ID = "daily_reminder"
        const val NOTIFICATION_ID = 4101
    }
}
