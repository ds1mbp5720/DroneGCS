package lee.project.dronegcs.feature.flight.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import lee.project.dronegcs.core.ui.overlay.BboxOverlay
import lee.project.dronegcs.core.ui.overlay.OverlayBox
import lee.project.dronegcs.core.video.frame.VideoFrame
import lee.project.dronegcs.domain.model.perception.DetectionBatch
import lee.project.dronegcs.feature.flight.presentation.FlightUiState
import lee.project.dronegcs.feature.flight.ui.status.StatusStrip
import lee.project.dronegcs.feature.flight.ui.video.VideoSurface
import lee.project.dronegcs.feature.flight.ui.video.fitRect

@Composable
fun FlightScreen(
    state: FlightUiState,
    frame: VideoFrame?,
    detections: DetectionBatch?,
    onOpenConnection: () -> Unit,
    onOpenDiagnostics: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        val container = with(LocalDensity.current) { Size(maxWidth.toPx(), maxHeight.toPx()) }
        val videoRect = frame?.let { fitRect(container, it.width, it.height) }
        VideoSurface(frame, videoRect)
        if (videoRect != null) {
            val boxes = detections?.items.orEmpty().map {
                OverlayBox(it.box.cx, it.box.cy, it.box.w, it.box.h, "${it.label} #${it.trackId}")
            }
            BboxOverlay(boxes, videoRect)
        }
        if (state.waitingForVideo) Text("영상 대기 중", Modifier.align(Alignment.Center), color = Color.White)
        StatusStrip(state, Modifier.align(Alignment.TopStart))
        Row(Modifier.align(Alignment.TopEnd)) {
            TextButton(onClick = onOpenConnection) { Text("연결") }
            TextButton(onClick = onOpenDiagnostics) { Text("진단") }
        }
    }
}