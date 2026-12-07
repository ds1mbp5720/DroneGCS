package lee.project.dronegcs.feature.flight

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lee.project.dronegcs.feature.flight.presentation.FlightViewModel
import lee.project.dronegcs.feature.flight.ui.FlightScreen

/** 공개 API: 네비게이션 진입점 하나. */
@Composable
fun FlightRoute(onOpenConnection: () -> Unit, onOpenDiagnostics: () -> Unit) {
    val vm: FlightViewModel = hiltViewModel()
    val state by vm.uiState.collectAsStateWithLifecycle()
    val frame by vm.frames.collectAsStateWithLifecycle()
    val detections by vm.detections.collectAsStateWithLifecycle()
    FlightScreen(state, frame, detections, onOpenConnection, onOpenDiagnostics)
}