package lee.project.dronegcs.data.detection.convert

import android.annotation.SuppressLint
import android.graphics.Bitmap
import lee.project.dronegcs.core.ai.model.ModelSpec
import lee.project.dronegcs.core.ai.preprocess.Letterbox
import lee.project.dronegcs.core.ai.preprocess.LetterboxGeometry
import lee.project.dronegcs.core.video.frame.VideoFrame

/** VideoFrame → letterbox 된 모델 입력(rgb). 추론 스레드 전용 — 버퍼를 재사용한다. */
internal class FrameToBitmap(size: Int = ModelSpec.INPUT_SIZE) {
    @SuppressLint("UseKtx")
    private val input = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    private val pixels = IntArray(size * size)
    val rgb = ByteArray(size * size * 3)

    /** 프레임을 잡지 못하면(이미 재사용됨) null. 원본 Bitmap 은 그리는 동안만 쥔다. */
    fun convert(frame: VideoFrame): LetterboxGeometry? {
        val src = frame.tryAcquire() ?: return null
        val g = LetterboxGeometry.Companion.of(frame.width, frame.height)
        try {
            Letterbox.draw(src, g, input)
        } finally {
            frame.release()
        }
        Letterbox.toRgb(input, pixels, rgb)
        return g
    }
}