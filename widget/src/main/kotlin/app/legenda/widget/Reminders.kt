package app.legenda.widget

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import app.legenda.core.data.AppSettings
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import kotlin.math.max

object Reminders {
    internal const val WORK_NAME = "daily-reminder"

    /**
     * Schedules the next daily reminder, or cancels it when reminders are off or the app is not set up.
     * Safe to call repeatedly: the pending time is kept rather than pushed further away.
     */
    fun schedule(context: Context, settings: AppSettings) {
        schedule(context, settings, ExistingWorkPolicy.REPLACE)
    }

    /**
     * The reminder worker reschedules itself with [ExistingWorkPolicy.APPEND_OR_REPLACE]: a plain REPLACE
     * would cancel the worker that is still running.
     */
    internal fun schedule(context: Context, settings: AppSettings, policy: ExistingWorkPolicy) {
        val workManager = WorkManager.getInstance(context)
        val store = ReminderStore(context)
        if (!settings.onboarded || !settings.remindersOn) {
            store.setPending(null)
            workManager.cancelUniqueWork(WORK_NAME)
            return
        }
        val now = System.currentTimeMillis()
        val fireAt = ReminderTiming.nextFireMillis(now, ZoneId.systemDefault(), settings.reminderHour, store.pending())
        store.setPending(fireAt)
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(max(0L, fireAt - now), TimeUnit.MILLISECONDS)
            .build()
        workManager.enqueueUniqueWork(WORK_NAME, policy, request)
    }
}

/** Two numbers in SharedPreferences: when the reminder is pending, and the last day it was handled. */
internal class ReminderStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun pending(): Long? = prefs.getLong(KEY_PENDING, NONE).takeIf { it != NONE }

    fun setPending(millis: Long?) {
        prefs.edit().apply {
            if (millis == null) remove(KEY_PENDING) else putLong(KEY_PENDING, millis)
        }.apply()
    }

    fun handledDay(): Long? = prefs.getLong(KEY_HANDLED_DAY, NONE).takeIf { it != NONE }

    fun markHandled(epochDay: Long) {
        prefs.edit().putLong(KEY_HANDLED_DAY, epochDay).apply()
    }

    private companion object {
        const val PREFS = "widget_reminders"
        const val KEY_PENDING = "pending_at"
        const val KEY_HANDLED_DAY = "handled_day"
        const val NONE = Long.MIN_VALUE
    }
}
