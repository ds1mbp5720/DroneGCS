package lee.project.dronegcs.core.video.frame

import android.graphics.Bitmap

/**
 * 풀 버퍼 한 장을 가리키는 래퍼. 생산자는 발행할 때 참조 1 을 쥐고, 다음 프레임으로 바꿀 때 release() 한다.
 * 소비자는 tryAcquire() → 사용 → release().
 */
class VideoFrame internal constructor(
    private val buffer: PooledBitmap,
    private val generation: Long,              // 이 프레임을 쓸 때의 버퍼 세대
    val width: Int,
    val height: Int,
    val arrivalNs: Long,                       // 디코딩 완료 시각 (port Clock 과 같은 시계)
    val rtpTimestamp: Long?,                   // 파일·카메라 입력원은 null
) {
    /** 세대가 같고 참조 > 0 일 때만 참조를 더하고 Bitmap 을 준다. 버퍼가 재사용됐으면 null (ABA 방지). */
    fun tryAcquire(): Bitmap? = if (buffer.tryAcquire(generation)) buffer.bitmap else null

    /** 참조가 0 이 되어야 생산자가 그 버퍼를 다시 쓴다. */
    fun release() = buffer.release(generation)
}