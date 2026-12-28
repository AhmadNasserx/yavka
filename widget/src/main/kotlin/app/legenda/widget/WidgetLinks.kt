package app.legenda.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import app.legenda.core.data.ProgressState
import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.nav.Route
import app.legenda.core.engine.session.SessionKind
import kotlinx.serialization.json.Json

/** Deep links into the app. The route travels as JSON in the `route` extra, which MainActivity decodes. */
internal object WidgetLinks {
    const val EXTRA_ROUTE = "route"
    private const val ACTIVITY = "app.legenda.MainActivity"
    private const val SCHEME = "legenda"
    private const val QUERY_ROUTE = "route"

    fun next(unitId: String, step: UnitStep): Route = when (step) {
        UnitStep.LESSON_1, UnitStep.LESSON_2, UnitStep.LESSON_3 -> Route.Session(SessionKind.LESSON, unitId, step)
        UnitStep.DRILL -> Route.Session(SessionKind.DRILL, unitId, step)
        UnitStep.INTERCEPT -> Route.Intercept(unitId)
        UnitStep.OPERATION -> Route.Operation(unitId)
    }

    fun nextRoute(progress: ProgressState): Route? =
        if (progress.currentUnitId.isEmpty()) null else next(progress.currentUnitId, progress.nextStep)

    fun encode(route: Route): String = Json.encodeToString(Route.serializer(), route)

    /**
     * An intent for the app. The data URI carries the route so that every route gets its own PendingIntent;
     * without a route the app opens on its start screen.
     */
    fun open(context: Context, route: Route?): Intent {
        val encoded = route?.let { encode(it) }
        val data = Uri.Builder()
            .scheme(SCHEME)
            .authority("widget")
            .appendPath("open")
            .apply { if (encoded != null) appendQueryParameter(QUERY_ROUTE, encoded) }
            .build()
        return Intent()
            .setClassName(context.packageName, ACTIVITY)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .setData(data)
            .apply { if (encoded != null) putExtra(EXTRA_ROUTE, encoded) }
    }
}
