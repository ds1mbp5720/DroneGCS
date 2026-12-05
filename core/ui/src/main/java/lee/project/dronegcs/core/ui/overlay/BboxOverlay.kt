package lee.project.dronegcs.core.ui.overlay

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import lee.project.dronegcs.core.ui.theme.Tokens
import kotlin.math.max

/** 원시값만 받는다 — core:ui 는 domain 을 모른다. 상자는 영상 기준 0..1 (중심·크기). */
data class OverlayBox(val cx: Float, val cy: Float, val w: Float, val h: Float, val label: String)

/** videoRect = 영상이 실제로 그려진 사각형 (ContentScale.Fit 결과). */
@Composable
fun BboxOverlay(boxes: List<OverlayBox>, videoRect: Rect, modifier: Modifier = Modifier, color: Color = Tokens.Accent) {
    val measurer = rememberTextMeasurer()
    val style = TextStyle(color = Color.White, fontSize = Tokens.OverlayLabel)
    Canvas(modifier.fillMaxSize()) {
        for (b in boxes) {
            val left = videoRect.left + (b.cx - b.w / 2f) * videoRect.width
            val top = videoRect.top + (b.cy - b.h / 2f) * videoRect.height
            drawRect(color, Offset(left, top), Size(b.w * videoRect.width, b.h * videoRect.height),
                style = Stroke(Tokens.OverlayStroke.toPx()))
            val text = measurer.measure(b.label, style)
            val labelTop = max(top - text.size.height, videoRect.top)          // 위 가장자리에서는 상자 안쪽으로
            drawRect(color, Offset(left, labelTop), Size(text.size.width.toFloat(), text.size.height.toFloat()))
            drawText(text, topLeft = Offset(left, labelTop))
        }
    }
}