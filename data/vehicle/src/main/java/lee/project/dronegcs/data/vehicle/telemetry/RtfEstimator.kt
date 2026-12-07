package lee.project.dronegcs.data.vehicle.telemetry

/**
 * 시뮬레이터 실시간 비율 = ATTITUDE.time_boot_ms 증가량 ÷ 폰 단조 시계 (5s 창).
 * 창이 1s 미만이면 null. time_boot_ms 가 되감기면(PX4 재시작) 창을 비운다.
 */
internal class RtfEstimator(
    private val windowNs: Long = 5_000_000_000L,
    private val minSpanNs: Long = 1_000_000_000L,
) {
    private val samples = ArrayDeque<Pair<Long, Long>>()     // (time_boot_ms, nowNs)

    fun update(timeBootMs: Long, nowNs: Long): Float? {
        if (samples.isNotEmpty() && timeBootMs < samples.last().first) samples.clear()
        samples.addLast(timeBootMs to nowNs)
        while (nowNs - samples.first().second > windowNs) samples.removeFirst()
        val (boot0, t0) = samples.first()
        val spanNs = nowNs - t0
        return if (spanNs < minSpanNs) null else ((timeBootMs - boot0) * 1e6 / spanNs).toFloat()
    }

    fun reset() = samples.clear()
}