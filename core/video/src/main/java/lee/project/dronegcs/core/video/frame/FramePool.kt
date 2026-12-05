package lee.project.dronegcs.core.video.frame

import android.graphics.Bitmap
import java.util.concurrent.atomic.AtomicReference

/** 같은 크기 Bitmap 을 참조 계수로 돌려 쓴다. 디코더 1 + 화면 2 + 추론 1 = 4장 (§7). */
class FramePool(val width: Int, val height: Int, size: Int = 4) {
    private val buffers =
        List(size) { PooledBitmap(Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)) }

    /** 참조 0 인 버퍼를 생산자 참조 1 로 잡는다. 모두 쓰는 중이면 null — 그 프레임은 드롭. */
    fun claim(): PooledBitmap? = buffers.firstOrNull { it.claim() }
}

class PooledBitmap internal constructor(val bitmap: Bitmap) {
    // (세대, 참조 수)를 한 객체로 묶어 함께 CAS 한다
    private data class State(val generation: Long, val refs: Int)

    private val state = AtomicReference(State(0L, 0))

    internal fun claim(): Boolean {
        val s = state.get()
        return s.refs == 0 && state.compareAndSet(s, State(s.generation + 1, 1))
    }

    /** claim 한 버퍼를 프레임으로 낸다. 생산자 참조 1 은 이 프레임이 넘겨받는다. */
    fun publish(arrivalNs: Long, rtpTimestamp: Long?): VideoFrame =
        VideoFrame(
            this,
            state.get().generation,
            bitmap.width,
            bitmap.height,
            arrivalNs,
            rtpTimestamp
        )

    internal fun tryAcquire(generation: Long): Boolean {
        while (true) {
            val s = state.get()
            if (s.generation != generation || s.refs == 0) return false
            if (state.compareAndSet(s, s.copy(refs = s.refs + 1))) return true
        }
    }

    internal fun release(generation: Long) {
        while (true) {
            val s = state.get()
            check(s.generation == generation && s.refs > 0) { "이미 놓은 프레임" }
            if (state.compareAndSet(s, s.copy(refs = s.refs - 1))) return
        }
    }
}