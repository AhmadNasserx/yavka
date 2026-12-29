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
import app.legenda.core.data.AppSettings
import app.legenda.core.data.Birthday
import app.legenda.core.data.ProgressState
import app.legenda.core.engine.nav.Route
import app.legenda.core.engine.session.SessionKind
import app.legenda.core.engine.text.Ru
import java.time.LocalDate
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
            val birthday = Birthday.isToday(settings.birthday, LocalDate.ofEpochDay(today))
            if ((birthday || !progress.activeToday) && canNotify(context)) {
                notify(context, settings, progress, today, birthday)
            }
        }
        Reminders.schedule(context, settings, ExistingWorkPolicy.APPEND_OR_REPLACE)
    }

    @SuppressLint("MissingPermission")
    private fun notify(
        context: Context,
        settings: AppSettings,
        progress: ProgressState,
        today: Long,
        birthday: Boolean,
    ) {
        val lines = context.resources.getStringArray(R.array.widget_reminder_lines)
        val message = ReminderCopy.choose(
            dueCount = progress.dueCount,
            epochDay = today,
            lineCount = lines.size,
            birthday = birthday,
            name = settings.realName,
            active = progress.activeToday,
        )
        val (text, route) = when (message) {
            is ReminderMessage.Due -> context.getString(R.string.widget_reminder_due, message.count) to
                Route.Session(SessionKind.REVIEW)
            is ReminderMessage.Line -> lines[message.index] to WidgetLinks.nextRoute(progress)
            is ReminderMessage.Birthday -> birthdayText(context, message, settings.stressMarks) to
                WidgetLinks.nextRoute(progress)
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

    private fun birthdayText(context: Context, message: ReminderMessage.Birthday, stressMarks: Boolean): String {
        val text = when {
            message.name.isEmpty() && message.lessonWaits -> context.getString(R.string.widget_reminder_birthday)
            message.name.isEmpty() -> context.getString(R.string.widget_reminder_birthday_active)
            message.lessonWaits -> context.getString(R.string.widget_reminder_birthday_named, message.name)
            else -> context.getString(R.string.widget_reminder_birthday_named_active, message.name)
        }
        return if (stressMarks) text else Ru.strip(text)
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
