package lee.project.dronegcs.nav

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import lee.project.dronegcs.feature.connection.ConnectionRoute
import lee.project.dronegcs.feature.diagnostics.DiagnosticsRoute
import lee.project.dronegcs.feature.flight.FlightRoute

private const val FLIGHT = "flight"
private const val CONNECTION = "connection"
private const val DIAGNOSTICS = "diagnostics"

/** 각 Route 에 이동 람다를 넣는다 — feature 끼리는 서로 모른다. */
@Composable
fun AppNavHost(nav: NavHostController = rememberNavController()) {
    NavHost(nav, startDestination = FLIGHT) {
        composable(FLIGHT) {
            FlightRoute(onOpenConnection = { nav.navigate(CONNECTION) }, onOpenDiagnostics = { nav.navigate(DIAGNOSTICS) })
        }
        composable(CONNECTION) { ConnectionRoute(onBack = { nav.popBackStack() }) }
        composable(DIAGNOSTICS) { DiagnosticsRoute(onBack = { nav.popBackStack() }) }
    }
}