package lee.project.dronegcs.core.ai.postprocess

import lee.project.dronegcs.core.ai.preprocess.LetterboxGeometry

/** 원본 영상 기준 0..1 (중심·크기). core 는 domain 을 모르므로 data 가 Box01 로 옮긴다. */
data class SourceBox(val cx: Float, val cy: Float, val w: Float, val h: Float)

object BoxMapper {
    /** 모델 입력 기준 0..1 상자 → letterbox 를 되돌려 원본 기준 0..1. 여백에 걸친 부분은 잘라낸다. */
    fun toSource(
        ymin: Float,
        xmin: Float,
        ymax: Float,
        xmax: Float,
        g: LetterboxGeometry
    ): SourceBox {
        fun x(v: Float) = ((v * g.size - g.padX) / g.scale / g.srcW).coerceIn(0f, 1f)
        fun y(v: Float) = ((v * g.size - g.padY) / g.scale / g.srcH).coerceIn(0f, 1f)
        val l = x(xmin);
        val r = x(xmax);
        val t = y(ymin);
        val b = y(ymax)
        return SourceBox((l + r) / 2f, (t + b) / 2f, r - l, b - t)
    }
}