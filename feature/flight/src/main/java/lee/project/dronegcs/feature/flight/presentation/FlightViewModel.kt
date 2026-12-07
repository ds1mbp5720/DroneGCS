package lee.project.dronegcs.feature.flight.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import lee.project.dronegcs.core.video.FrameSource
import lee.project.dronegcs.core.video.frame.VideoFrame
import lee.project.dronegcs.domain.model.perception.DetectionBatch
import lee.project.dronegcs.domain.model.vehicle.LinkState
import lee.project.dronegcs.domain.portui.DetectionFeed
import lee.project.dronegcs.domain.portui.UiClock
import lee.project.dronegcs.domain.portui.VehicleTelemetry
import javax.inject.Inject

@HiltViewModel
class FlightViewModel @Inject constructor(
    frameSource: FrameSource,
    detectionFeed: DetectionFeed,
    telemetry: VehicleTelemetry,
    clock: UiClock,
) : ViewModel() {
    val frames: StateFlow<VideoFrame?> = frameSource.frames
    val detections: StateFlow<DetectionBatch?> = detectionFeed.detections

    /** HUD 는 10Hz 로 샘플링한다(§12) — 텔레메트리 20Hz 를 그대로 그리지 않고, 멈춰도 링크 나이는 늘어난다. */
    private val refresh = flow { while (true) { emit(Unit); delay(100) } }

    val uiState: StateFlow<FlightUiState> = combine(
        frames.map { it == null }.distinctUntilChanged(), refresh,
    ) { waiting, _ ->
        val v = telemetry.state.value
        FlightUiState(
            waitingForVideo = waiting,
            link = v.link,
            mode = v.mode,
            intendedMode = v.intendedMode,
            armed = v.armed,
            altitudeM = v.altitudeRelM,
            batteryPct = v.batteryPct,
            linkAgeMs = if (v.link == LinkState.DISCONNECTED || v.lastHeartbeatNs == 0L) null
            else (clock.nowNs() - v.lastHeartbeatNs) / 1_000_000,
            rtf = v.rtf,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FlightUiState())
}