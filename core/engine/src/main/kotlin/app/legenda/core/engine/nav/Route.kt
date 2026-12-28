package app.legenda.core.engine.nav

import app.legenda.core.engine.model.UnitStep
import app.legenda.core.engine.session.SessionKind
import kotlinx.serialization.Serializable

/** Every screen of the app. Deep links from widgets carry a Route encoded as JSON. */
@Serializable
sealed interface Route {
    @Serializable
    data object Onboarding : Route

    @Serializable
    data class Main(val tab: Int = 0) : Route

    @Serializable
    data class Briefing(val unitId: String) : Route

    @Serializable
    data class Session(
        val kind: SessionKind,
        val unitId: String? = null,
        val step: UnitStep? = null,
        val stage: Int? = null,
    ) : Route

    @Serializable
    data class Intercept(val unitId: String) : Route

    @Serializable
    data class Operation(val unitId: String) : Route

    @Serializable
    data class Shadow(val unitId: String? = null) : Route

    @Serializable
    data object CipherHub : Route

    @Serializable
    data class Cipher(val groupId: String) : Route

    @Serializable
    data object Station : Route

    @Serializable
    data object Tray : Route

    @Serializable
    data object Legend : Route

    @Serializable
    data class Island(val islandId: String) : Route

    @Serializable
    data object Methods : Route

    @Serializable
    data object Album : Route

    @Serializable
    data object Settings : Route
}
