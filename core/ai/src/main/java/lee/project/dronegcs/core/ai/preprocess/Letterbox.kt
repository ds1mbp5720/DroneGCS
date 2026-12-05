package lee.project.dronegcs.core.ai.preprocess

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import lee.project.dronegcs.core.ai.model.ModelSpec
import kotlin.math.min

/** 비율을 유지해 size×size 에 넣을 때의 배율·여백. Bitmap 없는 순수 기하 — JVM 테스트 대상. */
data class LetterboxGeometry(
    val srcW: Int, val srcH: Int, val size: Int,
    val scale: Float, val padX: Float, val padY: Float,
) {
    companion object {
        fun of(srcW: Int, srcH: Int, size: Int = ModelSpec.INPUT_SIZE): LetterboxGeometry {
            val scale = min(size.toFloat() / srcW, size.toFloat() / srcH)
            return LetterboxGeometry(
                srcW, srcH, size, scale,
                padX = (size - srcW * scale) / 2f, padY = (size - srcH * scale) / 2f
            )
        }
    }
}

object Letterbox {
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)

    /** src 를 g 대로 out(size×size)에 그린다. 여백은 검정. */
    fun draw(src: Bitmap, g: LetterboxGeometry, out: Bitmap) {
        val canvas = Canvas(out)
        canvas.drawColor(Color.BLACK)
        canvas.drawBitmap(
            src,
            null,
            RectF(g.padX, g.padY, g.padX + g.srcW * g.scale, g.padY + g.srcH * g.scale),
            paint
        )
    }

    /** ARGB Bitmap → 모델 입력 RGB uint8. pixels·rgb 는 호출자가 재사용한다. */
    fun toRgb(bitmap: Bitmap, pixels: IntArray, rgb: ByteArray) {
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        for (i in pixels.indices) {
            val p = pixels[i]
            rgb[3 * i] = (p shr 16).toByte()
            rgb[3 * i + 1] = (p shr 8).toByte()
            rgb[3 * i + 2] = p.toByte()
        }
    }
}