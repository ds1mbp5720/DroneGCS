package config

import lee.project.dronegcs.domain.model.config.MissionConfig
import lee.project.dronegcs.domain.model.config.SafetyLimits
import org.junit.Assert.assertEquals
import org.junit.Test

// 기대값 출처: §5 SafetyLimits(전진 2·측면 1·수직 0.5 m/s, yaw 0.785 rad/s, 고도 2~30 m, 홈 100 m),
// §5 "MissionConfig 는 이 범위 안에서만 좁힐 수 있다 (clamp)", §5·§10 minScore 기본 0.5, §13.9 alertSound 기본 켬
class SafetyLimitsTest {
    private val d = MissionConfig()

    @Test
    fun 기본값은_상한과_같고_clamp_해도_그대로() {
        assertEquals(d, SafetyLimits.clamp(d))
        assertEquals(0.5f, d.minScore, 0f)
        assertEquals(true, d.alertSound)
        assertEquals(2.0f, d.maxFwdMs, 0f)
        assertEquals(30f, d.maxAltM, 0f)
    }

    @Test
    fun 상한보다_크면_상한으로() {
        val c = SafetyLimits.clamp(
            d.copy(
                maxFwdMs = 2.01f,
                maxRightMs = 5f,
                maxDownMs = 0.6f,
                maxYawRate = 1f,
                maxAltM = 31f,
                maxHomeDistM = 100.1f
            )
        )
        assertEquals(2.0f, c.maxFwdMs, 0f)
        assertEquals(1.0f, c.maxRightMs, 0f)
        assertEquals(0.5f, c.maxDownMs, 0f)
        assertEquals(0.785f, c.maxYawRate, 0f)
        assertEquals(30f, c.maxAltM, 0f)
        assertEquals(100f, c.maxHomeDistM, 0f)
    }

    @Test
    fun 상한과_같거나_안쪽이면_그대로() {
        val narrowed = d.copy(maxFwdMs = 1.5f, maxRightMs = 1.0f, maxAltM = 3f, maxHomeDistM = 50f)
        assertEquals(narrowed, SafetyLimits.clamp(narrowed))
    }

    @Test
    fun 음수_속도는_0으로() = assertEquals(0f, SafetyLimits.clamp(d.copy(maxFwdMs = -1f)).maxFwdMs, 0f)

    @Test
    fun 최저_고도는_2m_아래로_못_내린다() =
        assertEquals(2f, SafetyLimits.clamp(d.copy(minAltM = 1.9f)).minAltM, 0f)

    @Test
    fun 최고_고도는_최저_고도보다_낮을_수_없다() {
        val c = SafetyLimits.clamp(d.copy(minAltM = 5f, maxAltM = 4f))
        assertEquals(5f, c.minAltM, 0f)
        assertEquals(5f, c.maxAltM, 0f)
    }

    @Test
    fun 점수_임계값은_0에서_1() {
        assertEquals(1f, SafetyLimits.clamp(d.copy(minScore = 1.5f)).minScore, 0f)
        assertEquals(0f, SafetyLimits.clamp(d.copy(minScore = -0.1f)).minScore, 0f)
    }

    @Test
    fun NaN_은_기본값으로() {
        val c = SafetyLimits.clamp(d.copy(maxFwdMs = Float.NaN, maxAltM = Float.NaN))
        assertEquals(d.maxFwdMs, c.maxFwdMs, 0f)
        assertEquals(d.maxAltM, c.maxAltM, 0f)
    }

    @Test
    fun 경고음_끔은_clamp_가_건드리지_않는다() =
        assertEquals(false, SafetyLimits.clamp(d.copy(alertSound = false)).alertSound)
}