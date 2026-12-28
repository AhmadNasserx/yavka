package app.legenda.feature.session

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import app.legenda.core.engine.nav.Navigate
import app.legenda.core.engine.nav.Route

@Composable
fun SessionScreen(route: Route.Session, navigate: Navigate, onExit: () -> Unit) {
    Text("Session")
}
