package lee.project.dronegcs.data.vehicle.telemetry

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RtfEstimatorTest {
    private val ms = 1_000_000L

    @Test
    fun 시뮬레이터가_절반_속도면_0_5() {
        val e = RtfEstimator()
        var rtf: Float? = null
        for (k in 0..40) rtf = e.update(timeBootMs = k * 25L, nowNs = k * 50 * ms)   // 실제 50ms 마다 sim 25ms
        assertEquals(0.5f, rtf!!, 1e-3f)
    }

    @Test
    fun 창이_1초_미만이면_null() {
        val e = RtfEstimator()
        for (k in 0..10) assertNull(e.update(k * 50L, k * 50 * ms))          // 0.5s
    }

    @Test
    fun 오래된_표본은_5초_창에서_빠진다() {
        val e = RtfEstimator()
        for (k in 0..100) e.update(k * 25L, k * 50 * ms)        // 5s 동안 0.5
        var rtf: Float? = null
        for (k in 101..200) rtf = e.update(2_500L + (k - 100) * 50L, k * 50 * ms)   // 이후 5s 동안 1.0
        assertEquals(1.0f, rtf!!, 1e-3f)
    }

    @Test
    fun time_boot_ms_가_되감기면_창을_비운다() {
        val e = RtfEstimator()
        for (k in 0..40) e.update(10_000L + k * 50L, k * 50 * ms)
        assertNull(e.update(100L, 41 * 50 * ms))                      // PX4 재시작
    }
}