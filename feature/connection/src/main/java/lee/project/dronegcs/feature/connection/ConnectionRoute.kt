package lee.project.dronegcs.feature.connection

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import lee.project.dronegcs.feature.connection.presentation.ConnectionViewModel
import lee.project.dronegcs.feature.connection.ui.ConnectionScreen

/** 공개 API: 네비게이션 진입점 하나. */
@Composable
fun ConnectionRoute(onBack: () -> Unit) {
    val vm: ConnectionViewModel = hiltViewModel()
    val state by vm.uiState.collectAsStateWithLifecycle()
    ConnectionScreen(
        state,
        onPortChange = vm::onPortChange,
        onSelectVideo = vm::selectVideo,
        onSelectDetection = vm::selectDetection,
        onConnect = vm::connect,
        onDisconnect = vm::disconnect,
        onBack = onBack,
    )
}