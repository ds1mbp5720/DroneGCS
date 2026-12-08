package lee.project.dronegcs.data.vehicle.offboard

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import lee.project.dronegcs.domain.model.command.WatchdogExpired
import lee.project.dronegcs.domain.model.control.VelocityBody
import lee.project.dronegcs.domain.port.FakeClock
import lee.project.dronegcs.domain.port.FakeTicker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// 기대값 출처 §5·§6·§12, §15 「송신 워치독」 행 — 마지막 setVelocity 이후 갱신 없이 흐른 시간
// | 나이          | 송신            | 이벤트
// | 249·250ms     | 값 그대로       |
// | 251ms         | 0 속도          |
// | 1000ms        | 0 속도          | 없음
// | 1001ms        | 0 속도          | WatchdogExpired(epoch) — 1회
// | 1500ms        | 0 속도          |
// | 1501ms        | 송신 중지       | 그 뒤 같은 epoch 의 setVelocity 거부, 새 epoch 는 받음
class SetpointWatchdogTest {
    private val ms = 1_000_000L
    private val clock = FakeClock()
    private val w = SetpointWatchdog()

    private fun sp(createdNs: Long = clock.nowNs()) = VelocityBody(1f, 0.5f, -0.2f, 0.3f, createdNs)
    private fun zero(createdNs: Long = 0) = VelocityBody(0f, 0f, 0f, 0f, createdNs)

    private fun tickAt(ageMs: Long): SetpointWatchdog.Tick {
        clock.nowNs = ageMs * ms
        return w.onTick(clock.nowNs())
    }

    @Test
    fun 갱신_없이_249_250ms는_값_251ms는_0() {
        val v = sp()
        w.set(v, epoch = 1)
        assertEquals(v, tickAt(249).send)
        assertEquals(v, tickAt(250).send)
        assertEquals(zero(), tickAt(251).send)
    }

    @Test
    fun 1s_넘으면_WatchdogExpired_한_번()
    {
        w.set(sp(), epoch = 4)
        assertNull(tickAt(1000).expired)
        assertEquals(WatchdogExpired(4), tickAt(1001).expired)
        assertNull(tickAt(1050).expired)
        assertEquals(zero(), tickAt(1050).send)
    }

    @Test
    fun 1_5s_넘으면_송신_중지()
    {
        w.set(sp(), epoch = 1)
        assertEquals(zero(), tickAt(1500).send)
        assertNull(tickAt(1501).send)
        assertNull(tickAt(3000).send)
    }

    @Test
    fun 중지_뒤_같은_epoch는_거부_새_epoch는_받는다() {
        w.set(sp(), epoch = 5)
        tickAt(1501)
        assertFalse(w.set(sp(), epoch = 5))
        assertNull(tickAt(1550).send)
        val v = sp()
        assertTrue(w.set(v, epoch = 6))
        assertEquals(v, tickAt(1550).send)
    }

    @Test
    fun 틱이_건너뛰어도_WatchdogExpired는_낸다() {
        w.set(sp(), epoch = 2)
        val t = tickAt(1600)
        assertEquals(WatchdogExpired(2), t.expired)
        assertNull(t.send)
    }

    @Test
    fun 새_값이_오면_다시_값() {
        w.set(sp(), epoch = 1)
        tickAt(400)
        val v = sp()
        w.set(v, epoch = 1)
        assertEquals(v, tickAt(450).send)
    }

    @Test
    fun null이면_보내지_않는다() {
        w.set(sp(), epoch = 1)
        w.set(null, epoch = 1)
        assertEquals(SetpointWatchdog.Tick(null, null), tickAt(10))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun actor가_멈춰도_공용_ticker로_단계_진행() = runTest {
        val ticker = FakeTicker()
        val stream = SetpointStream()
        val sent = mutableListOf<VelocityBody?>()
        val expired = mutableListOf<WatchdogExpired>()
        val unconfined = UnconfinedTestDispatcher(testScheduler)
        backgroundScope.launch(unconfined) { ticker.ticks.collect { sent += stream.onTick(it) } }
        backgroundScope.launch(unconfined) { stream.expired.collect { expired += it } }

        val v = sp()
        stream.set(v, epoch = 3)                    // actor 는 이 한 번 뒤 멈춘다
        repeat(32) {                                // 50 … 1600ms, 20Hz
            clock.advanceMs(50)
            ticker.tick(clock.nowNs())
        }
        runCurrent()

        assertEquals(List(5) { v }, sent.subList(0, 5))           // 50~250ms
        assertEquals(List(25) { zero() }, sent.subList(5, 30))    // 300~1500ms
        assertEquals(listOf(null, null), sent.subList(30, 32))    // 1550·1600ms 중지
        assertEquals(listOf(WatchdogExpired(3)), expired)
    }
}