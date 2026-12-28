package app.legenda.widget

import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.nav.Route
import app.legenda.core.engine.session.SessionKind
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class RouteLinksTest {

    private val unit = "s1u01"

    private fun decode(encoded: String): Route = Json.decodeFromString(Route.serializer(), encoded)

    @Test
    fun lessonsOpenALessonSession() {
        assertEquals(Route.Session(SessionKind.LESSON, unit, UnitStep.LESSON_1), WidgetLinks.next(unit, UnitStep.LESSON_1))
        assertEquals(Route.Session(SessionKind.LESSON, unit, UnitStep.LESSON_3), WidgetLinks.next(unit, UnitStep.LESSON_3))
    }

    @Test
    fun drillOpensADrillSession() {
        assertEquals(Route.Session(SessionKind.DRILL, unit, UnitStep.DRILL), WidgetLinks.next(unit, UnitStep.DRILL))
    }

    @Test
    fun interceptAndOperationOpenTheirScreens() {
        assertEquals(Route.Intercept(unit), WidgetLinks.next(unit, UnitStep.INTERCEPT))
        assertEquals(Route.Operation(unit), WidgetLinks.next(unit, UnitStep.OPERATION))
    }

    @Test
    fun everyStepSurvivesTheJsonRoundTrip() {
        UnitStep.entries.forEach { step ->
            val route = WidgetLinks.next(unit, step)
            assertEquals(route, decode(WidgetLinks.encode(route)))
        }
    }

    @Test
    fun reviewAndMainRoutesRoundTrip() {
        val review = Route.Session(SessionKind.REVIEW)
        assertEquals(review, decode(WidgetLinks.encode(review)))
        assertEquals(Route.Main(), decode(WidgetLinks.encode(Route.Main())))
    }

    @Test
    fun distinctRoutesEncodeDifferently() {
        val encoded = UnitStep.entries.map { WidgetLinks.encode(WidgetLinks.next(unit, it)) }
        assertEquals(encoded.size, encoded.toSet().size)
    }
}
