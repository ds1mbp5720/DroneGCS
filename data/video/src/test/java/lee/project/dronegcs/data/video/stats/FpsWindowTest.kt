package lee.project.dronegcs.data.video.stats

import org.junit.Assert
import org.junit.Test

class FpsWindowTest {
    private val sec = 1_000_000_000L

    @Test
    fun 초당_30장_입력이면_30() {
        val w = FpsWindow()
        for (k in 0..30) w.add(k * sec / 30)            // 0 ~ 1s, 31장
        Assert.assertEquals(30f, w.fps(sec), 0.01f)              // 창 (0, 1s] — 0 시각 1장은 빠진다
    }

    @Test
    fun 창은_1초() {
        val w = FpsWindow()
        w.add(500_000_000); w.add(1_200_000_000)
        Assert.assertEquals(2f, w.fps(1_400_000_000), 0.01f)
        Assert.assertEquals(1f, w.fps(1_600_000_000), 0.01f)
    }

    @Test
    fun 정지하면_0() {
        val w = FpsWindow()
        for (k in 0 until 30) w.add(k * sec / 30)
        Assert.assertEquals(0f, w.fps(3 * sec), 0.01f)
    }
}