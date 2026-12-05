package lee.project.dronegcs.feature.flight.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import lee.project.dronegcs.core.video.FrameSource
import lee.project.dronegcs.core.video.frame.VideoFrame
import lee.project.dronegcs.domain.model.perception.DetectionBatch
import lee.project.dronegcs.domain.portui.DetectionFeed
import javax.inject.Inject

@HiltViewModel
class FlightViewModel @Inject constructor(
    frameSource: FrameSource,
    detectionFeed: DetectionFeed,
) : ViewModel() {
    val frames: StateFlow<VideoFrame?> = frameSource.frames
    val detections: StateFlow<DetectionBatch?> = detectionFeed.detections

    val uiState: StateFlow<FlightUiState> = frames
        .map { FlightUiState(waitingForVideo = it == null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FlightUiState())
}