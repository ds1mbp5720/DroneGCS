package lee.project.dronegcs.feature.connection.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import lee.project.dronegcs.core.ui.theme.Tokens
import lee.project.dronegcs.domain.model.source.DetectionSourceId
import lee.project.dronegcs.domain.model.source.VideoSourceId
import lee.project.dronegcs.domain.model.vehicle.LinkState
import lee.project.dronegcs.feature.connection.presentation.ConnectionUiState

@Composable
fun ConnectionScreen(
    state: ConnectionUiState,
    onPortChange: (String) -> Unit,
    onSelectVideo: (VideoSourceId) -> Unit,
    onSelectDetection: (DetectionSourceId) -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onBack: () -> Unit,
) {
    val idle = state.link == LinkState.DISCONNECTED
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onBack) { Text("← 비행 화면") }
        Text("링크: ${state.link.name}")
        OutlinedTextField(
            value = state.portText,
            onValueChange = onPortChange,
            label = { Text("MAVLink 수신 포트 (UDP)") },
            enabled = idle,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        Text("영상 수신 포트: ${state.videoPort} (RTP/H.264)")

        Text("영상 입력원")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            state.videoOptions.forEach { id ->
                FilterChip(selected = state.selection?.video == id, onClick = { onSelectVideo(id) }, label = { Text(id.name) })
            }
        }
        Text("탐지 입력원")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            state.detectionOptions.forEach { id ->
                FilterChip(selected = state.selection?.detection == id, onClick = { onSelectDetection(id) }, label = { Text(id.name) })
            }
        }

        if (idle) Button(onClick = onConnect, enabled = state.port != null) { Text("연결") }
        else OutlinedButton(onClick = onDisconnect) { Text("끊기") }
        state.error?.let { Text(it, color = Tokens.Danger) }
    }
}