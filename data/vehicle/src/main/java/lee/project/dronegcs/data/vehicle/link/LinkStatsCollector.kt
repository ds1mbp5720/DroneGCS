package lee.project.dronegcs.data.vehicle.link

import com.divpundir.mavlink.definitions.common.Timesync
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import lee.project.dronegcs.domain.model.vehicle.LinkStats

/** RTT(TIMESYNC 왕복)·CURRENT_MODE 나이·송신 FIFO → LinkStats. */
internal class LinkStatsCollector {
    private val _stats = MutableStateFlow(LinkStats.NONE)
    val stats: StateFlow<LinkStats> = _stats.asStateFlow()
    @Volatile private var lastTs1 = 0L
    @Volatile private var lastCurrentModeNs = 0L

    /** tc1 = 0 이면 PX4 가 tc1 = 자기 시각, ts1 = 우리 값 그대로 회신한다. */
    fun timesyncRequest(nowNs: Long): Timesync {
        lastTs1 = nowNs
        return Timesync(tc1 = 0L, ts1 = nowNs)
    }

    fun onTimesync(msg: Timesync, nowNs: Long) {
        if (msg.tc1 != 0L && msg.ts1 == lastTs1) _stats.update { it.copy(rttMs = (nowNs - msg.ts1) / 1e6f) }
    }

    fun onCurrentMode(nowNs: Long) {
        lastCurrentModeNs = nowNs
    }

    fun onTick(nowNs: Long, queueDepth: Int, sendLatencyMs: Float) = _stats.update {
        it.copy(
            currentModeAgeMs = lastCurrentModeNs.takeIf { t -> t > 0 }?.let { t -> (nowNs - t) / 1_000_000 },
            sendQueueDepth = queueDepth,
            sendLatencyMs = sendLatencyMs,
        )
    }

    fun reset() {
        lastTs1 = 0L
        lastCurrentModeNs = 0L
        _stats.value = LinkStats.NONE
    }
}