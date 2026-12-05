package lee.project.dronegcs.feature.flight.ui.video

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import lee.project.dronegcs.core.video.frame.VideoFrame
import kotlin.math.min
import kotlin.math.roundToInt

/** ContentScale.Fit 로 영상이 놓일 사각형. 오버레이·표적 탭이 같은 사각형을 쓴다. */
fun fitRect(container: Size, frameW: Int, frameH: Int): Rect {
    val scale = min(container.width / frameW, container.height / frameH)
    val w = frameW * scale
    val h = frameH * scale
    val left = (container.width - w) / 2f
    val top = (container.height - h) / 2f
    return Rect(left, top, left + w, top + h)
}

private class Shown(val frame: VideoFrame, val image: ImageBitmap)

/**
 * 화면이 최근 2장을 쥔다. 바로 전 프레임은 RenderThread 가 아직 그리고 있을 수 있어,
 * 두 단계 전 것(이미 화면 목록에서 빠짐)부터 놓는다 — 디코더가 그리는 중인 버퍼를 덮지 않게.
 * 잡지 못한 프레임(이미 재사용됨)은 건너뛰고 이전 그림을 유지한다.
 */
@Composable
fun VideoSurface(frame: VideoFrame?, videoRect: Rect?, modifier: Modifier = Modifier) {
    var shown by remember { mutableStateOf<Shown?>(null) }
    val held = remember { ArrayDeque<VideoFrame>() }
    LaunchedEffect(frame) {
        val bitmap = frame?.tryAcquire() ?: return@LaunchedEffect
        shown = Shown(frame, bitmap.asImageBitmap())
        held.addLast(frame)
        if (held.size > 2) held.removeFirst().release()
    }
    DisposableEffect(Unit) { onDispose { held.forEach { it.release() }; held.clear() } }

    Canvas(modifier.fillMaxSize()) {
        val s = shown ?: return@Canvas
        val r = videoRect ?: return@Canvas
        drawImage(
            s.image,
            dstOffset = IntOffset(r.left.roundToInt(), r.top.roundToInt()),
            dstSize = IntSize(r.width.roundToInt(), r.height.roundToInt()),
        )
    }
}