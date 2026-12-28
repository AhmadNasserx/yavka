package app.legenda.core.data

import android.content.Context
import app.legenda.core.data.db.LegendaDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Process-wide dependency container. Obtain it with [get]. */
class AppGraph private constructor(
    appContext: Context,
    val clock: AppClock,
    val days: AppDays,
) {
    /** Lives as long as the process. Background work that must outlive a screen runs here. */
    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val database: LegendaDatabase by lazy { LegendaDatabase.build(appContext) }
    private val notifier: ProgressChangeNotifier by lazy { ProgressChangeNotifier(appScope, appContext) }

    val course: CourseRepository by lazy { AssetCourseRepository(appContext) }

    val settings: SettingsRepository by lazy {
        DataStoreSettingsRepository(appContext.settingsStore)
    }

    val progress: ProgressRepository by lazy {
        RoomProgressRepository(database, course, settings, clock, days) { notifier.changed() }
    }

    companion object {
        /** Set by :widget; the repositories call it after every progress change. */
        @Volatile
        var onProgressChanged: (suspend (Context) -> Unit)? = null

        @Volatile
        private var instance: AppGraph? = null

        fun get(context: Context): AppGraph =
            instance ?: synchronized(this) {
                instance ?: AppGraph(context.applicationContext, AppClock.System, AppDays.System).also {
                    instance = it
                }
            }

        /** An independent graph with its own clock and day provider, for tests. */
        fun create(context: Context, clock: AppClock, days: AppDays): AppGraph =
            AppGraph(context.applicationContext, clock, days)
    }
}
