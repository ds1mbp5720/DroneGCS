package lee.project.dronegcs.feature.connection.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import lee.project.dronegcs.domain.model.config.MavlinkEndpoint
import lee.project.dronegcs.domain.model.config.VideoEndpoint
import lee.project.dronegcs.domain.model.source.DetectionSourceId
import lee.project.dronegcs.domain.model.source.VideoSourceId
import lee.project.dronegcs.domain.model.vehicle.LinkState
import lee.project.dronegcs.domain.portui.ConnectionControl
import lee.project.dronegcs.domain.portui.SourceControl
import lee.project.dronegcs.domain.portui.SourceSelection
import javax.inject.Inject

data class ConnectionUiState(
    val link: LinkState = LinkState.DISCONNECTED,
    val portText: String = MavlinkEndpoint().localPort.toString(),
    val videoPort: Int = VideoEndpoint().port,             // 표시만 — RTP 입력원이 생기면 설정으로
    val videoOptions: List<VideoSourceId> = emptyList(),
    val detectionOptions: List<DetectionSourceId> = emptyList(),
    val selection: SourceSelection? = null,
    val error: String? = null,
) {
    val port: Int? get() = portText.toIntOrNull()?.takeIf { it in 1024..65535 }
}

/** 공중 잠금(비행 중 입력원 교체 금지)은 availableActions 가 생기는 A2-10 에서. */
@HiltViewModel
class ConnectionViewModel @Inject constructor(
    private val connection: ConnectionControl,
    private val sources: SourceControl,
) : ViewModel() {
    private val form = MutableStateFlow(ConnectionUiState())

    val uiState: StateFlow<ConnectionUiState> = combine(form, connection.state, connection.error, sources.current) { f, link, linkError, sel ->
        f.copy(
            link = link, selection = sel, videoOptions = sources.videoOptions, detectionOptions = sources.detectionOptions,
            error = f.error ?: linkError?.let { "연결 실패: $it" },      // bind 실패는 수신 스레드에서 나서 여기로 온다
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ConnectionUiState())

    fun onPortChange(text: String) = form.update { it.copy(portText = text.filter(Char::isDigit).take(5), error = null) }

    fun selectVideo(id: VideoSourceId) {
        select(id, uiState.value.selection?.detection ?: return)
    }

    fun selectDetection(id: DetectionSourceId) {
        select(uiState.value.selection?.video ?: return, id)
    }

    private fun select(video: VideoSourceId, detection: DetectionSourceId) {
        runCatching { sources.select(video, detection) }
            .onFailure { e -> form.update { it.copy(error = "입력원 전환 실패: ${e.message}") } }
    }

    fun connect() {
        val port = uiState.value.port ?: return form.update { it.copy(error = "포트는 1024~65535") }
        form.update { it.copy(error = null) }
        viewModelScope.launch {
            // connect 는 바로 돌아온다(첫 패킷 대기는 수신 스레드). 화면을 나가도 연결은 앱 범위에 남는다
            try {
                connection.connect(MavlinkEndpoint(port))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                form.update { it.copy(error = "연결 실패: ${e.message}") }
            }
        }
    }

    fun disconnect() {
        viewModelScope.launch { connection.disconnect() }
    }
}