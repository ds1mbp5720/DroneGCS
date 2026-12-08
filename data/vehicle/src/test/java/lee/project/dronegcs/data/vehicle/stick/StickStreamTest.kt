package lee.project.dronegcs.data.vehicle.stick

import lee.project.dronegcs.domain.model.control.StickInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// 기대값 출처
// §5·§6 TTL: 250ms "넘게" 갱신이 없으면 중립 → 249·250ms 값, 251ms 중립. 누르고 있는 동안 UI 가 20Hz 로 재각인 → 안 떨어짐
// §6 MANUAL_CONTROL: x = pitch·y = roll·r = yaw (−1000..1000), z = throttle (0..1000, 가운데 500)
// | 입력                         | x     | y     | z    | r
// | 중립(null)                   | 0     | 0     | 500  | 0
// | throttle 1 / −1              |       |       | 1000 / 0 |
// | pitch 1, roll −1, yaw 0.5    | 1000  | −1000 |      | 500
// | 범위 밖 pitch 1.5 / NaN      | 1000 / 0 (clamp, NaN 은 0)
class StickStreamTest {
    private val ms = 1_000_000L
    private val stick = StickStream()

    private fun input(
        createdNs: Long = 0,
        roll: Float = 0f, pitch: Float = 0f, yaw: Float = 0f, throttle: Float = 0f,
    ) = StickInput(roll, pitch, yaw, throttle, createdNs)

    @Test
    fun 갱신_없이_249_250ms는_값_251ms는_중립() {
        val v = input(pitch = 0.5f)
        stick.set(v)
        assertEquals(v, stick.valueAt(249 * ms))
        assertEquals(v, stick.valueAt(250 * ms))
        assertNull(stick.valueAt(251 * ms))
    }

    @Test
    fun 누르고_있으면_중립으로_떨어지지_않는다() {
        var t = 0L
        while (t <= 2_000 * ms) {
            stick.set(input(createdNs = t, pitch = 0.5f))     // 같은 값, 새 시각 (UI 20Hz 재각인)
            t += 50 * ms
            assertEquals(0.5f, stick.valueAt(t)!!.pitch, 0f)
        }
    }

    @Test
    fun null이면_중립() {
        stick.set(input(pitch = 0.5f))
        stick.set(null)
        assertNull(stick.valueAt(0))
    }

    @Test
    fun 중립은_x_y_r_0_z_500() {
        val mc = StickStream.manualControl(null, targetSystem = 1)
        assertEquals(listOf<Short>(0, 0, 500, 0), listOf(mc.x, mc.y, mc.z, mc.r))
        assertEquals(1.toUByte(), mc.target)
    }

    @Test
    fun 스로틀_끝은_z_1000과_0() {
        assertEquals(1000.toShort(), StickStream.manualControl(input(throttle = 1f), 1).z)
        assertEquals(0.toShort(), StickStream.manualControl(input(throttle = -1f), 1).z)
    }

    @Test
    fun 축_매핑() {
        val mc = StickStream.manualControl(input(pitch = 1f, roll = -1f, yaw = 0.5f), 1)
        assertEquals(listOf<Short>(1000, -1000, 500), listOf(mc.x, mc.y, mc.r))
    }

    @Test
    fun 범위_밖은_자르고_NaN은_0() {
        assertEquals(1000.toShort(), StickStream.manualControl(input(pitch = 1.5f), 1).x)
        assertEquals(0.toShort(), StickStream.manualControl(input(pitch = Float.NaN), 1).x)
        assertEquals(500.toShort(), StickStream.manualControl(input(throttle = Float.NaN), 1).z)
    }
}