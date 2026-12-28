package app.legenda.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import app.legenda.core.engine.nav.Navigate
import app.legenda.core.engine.nav.Route
import app.legenda.feature.field.IslandScreen
import app.legenda.feature.field.InterceptScreen
import app.legenda.feature.field.LegendScreen
import app.legenda.feature.field.OperationScreen
import app.legenda.feature.field.ShadowScreen
import app.legenda.feature.games.CipherHubScreen
import app.legenda.feature.games.CipherScreen
import app.legenda.feature.games.StationScreen
import app.legenda.feature.games.TrayScreen
import app.legenda.feature.home.AlbumScreen
import app.legenda.feature.home.MainScreen
import app.legenda.feature.home.MethodsScreen
import app.legenda.feature.home.OnboardingScreen
import app.legenda.feature.home.SettingsScreen
import app.legenda.feature.session.BriefingScreen
import app.legenda.feature.session.SessionScreen

@Composable
fun LegendaNavHost(
    startRoute: Route,
    incomingRoute: Route?,
    onRouteConsumed: () -> Unit,
) {
    val navController = rememberNavController()
    // Only the screen in front may move on, so a double tap neither opens a screen twice nor leaves twice.
    fun inFront(): Boolean =
        navController.currentBackStackEntry?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true
    val navigate: Navigate = { route -> if (inFront()) navController.navigate(route) }
    val back: () -> Unit = {
        if (inFront() && navController.previousBackStackEntry != null) navController.popBackStack()
    }

    LaunchedEffect(incomingRoute) {
        val route = incomingRoute ?: return@LaunchedEffect
        if (route is Route.Main) {
            navController.navigate(route) { popUpTo<Route.Main> { inclusive = true } }
        } else {
            navController.navigate(route)
        }
        onRouteConsumed()
    }

    NavHost(navController = navController, startDestination = startRoute) {
        composable<Route.Onboarding> {
            OnboardingScreen(onDone = {
                navController.navigate(Route.Main()) {
                    popUpTo<Route.Onboarding> { inclusive = true }
                }
            })
        }
        composable<Route.Main> { entry ->
            MainScreen(initialTab = entry.toRoute<Route.Main>().tab, navigate = navigate)
        }
        composable<Route.Briefing> { entry ->
            BriefingScreen(unitId = entry.toRoute<Route.Briefing>().unitId, navigate = navigate, onBack = back)
        }
        composable<Route.Session> { entry ->
            SessionScreen(route = entry.toRoute<Route.Session>(), navigate = navigate, onExit = back)
        }
        composable<Route.Intercept> { entry ->
            InterceptScreen(unitId = entry.toRoute<Route.Intercept>().unitId, onExit = back)
        }
        composable<Route.Operation> { entry ->
            OperationScreen(unitId = entry.toRoute<Route.Operation>().unitId, onExit = back)
        }
        composable<Route.Shadow> { entry ->
            ShadowScreen(unitId = entry.toRoute<Route.Shadow>().unitId, onExit = back)
        }
        composable<Route.CipherHub> {
            CipherHubScreen(navigate = navigate, onBack = back)
        }
        composable<Route.Cipher> { entry ->
            CipherScreen(groupId = entry.toRoute<Route.Cipher>().groupId, onExit = back)
        }
        composable<Route.Station> {
            StationScreen(onExit = back)
        }
        composable<Route.Tray> {
            TrayScreen(onExit = back)
        }
        composable<Route.Legend> {
            LegendScreen(navigate = navigate, onBack = back)
        }
        composable<Route.Island> { entry ->
            IslandScreen(islandId = entry.toRoute<Route.Island>().islandId, onExit = back)
        }
        composable<Route.Methods> {
            MethodsScreen(onBack = back)
        }
        composable<Route.Album> {
            AlbumScreen(onBack = back)
        }
        composable<Route.Settings> {
            SettingsScreen(onBack = back)
        }
    }
}
