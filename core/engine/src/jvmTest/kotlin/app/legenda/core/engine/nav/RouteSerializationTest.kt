package app.legenda.core.engine.nav

import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.session.SessionKind
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class RouteSerializationTest {

    private val json = Json

    @Test
    fun sessionRouteRoundTrips() {
        val route: Route = Route.Session(SessionKind.LESSON, unitId = "s1u01", step = UnitStep.LESSON_2)
        val encoded = json.encodeToString(Route.serializer(), route)
        assertEquals(route, json.decodeFromString(Route.serializer(), encoded))
    }

    @Test
    fun objectRouteRoundTrips() {
        val route: Route = Route.CipherHub
        val encoded = json.encodeToString(Route.serializer(), route)
        assertEquals(route, json.decodeFromString(Route.serializer(), encoded))
    }

    @Test
    fun mainRouteKeepsTab() {
        val route: Route = Route.Main(tab = 2)
        val encoded = json.encodeToString(Route.serializer(), route)
        assertEquals(route, json.decodeFromString(Route.serializer(), encoded))
    }
}
