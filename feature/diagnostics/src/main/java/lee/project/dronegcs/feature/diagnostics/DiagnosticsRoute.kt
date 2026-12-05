package lee.project.dronegcs.feature.diagnostics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lee.project.dronegcs.feature.diagnostics.presentation.DiagnosticsViewModel
import lee.project.dronegcs.feature.diagnostics.ui.DiagnosticsScreen

@Composable
fun DiagnosticsRoute(onBack: () -> Unit) {
    val vm: DiagnosticsViewModel = hiltViewModel()
    val snapshot by vm.snapshot.collectAsStateWithLifecycle()
    DiagnosticsScreen(snapshot, onBack)
}