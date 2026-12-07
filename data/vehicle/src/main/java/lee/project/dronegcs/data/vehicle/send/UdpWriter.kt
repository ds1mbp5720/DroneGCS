package lee.project.dronegcs.data.vehicle.send

import com.divpundir.mavlink.api.MavMessage
import kotlinx.coroutines.channels.Channel
import lee.project.dronegcs.core.mavlink.transport.UdpTransport
import lee.project.dronegcs.domain.port.Clock
import lee.project.dronegcs.domain.port.Logger
import java.util.concurrent.atomic.AtomicInteger

/** 송신은 모두 여기로 — 소켓 쓰기와 MAVLink 시퀀스 카운터는 run() 코루틴 하나만 만진다 (§12). */
internal class UdpWriter(
    private val transport: UdpTransport,
    private val clock: Clock,
    private val logger: Logger,
) {
    // 메시지 타입마다 제네릭 send<T : MavMessage<T>> 를 불러야 해 큐에는 쓰기 동작을 담는다
    private class Pending(val name: String, val queuedNs: Long, val write: () -> Unit)

    private val channel = Channel<Pending>(Channel.UNLIMITED)
    private val depth = AtomicInteger()
    @Volatile var lastLatencyMs = 0f
        private set
    val queueDepth: Int get() = depth.get()

    /** 어느 스레드에서 불러도 된다. 막히지 않는다. */
    fun <T : MavMessage<T>> send(message: T) {
        depth.incrementAndGet()                // 먼저 올려야 writer 가 먼저 빼도 음수가 안 된다
        val p = Pending(message::class.simpleName ?: "?", clock.nowNs()) { transport.send(message) }
        if (!channel.trySend(p).isSuccess) depth.decrementAndGet()
    }

    /** writer 전용 스레드에서 돈다. */
    suspend fun run() {
        for (p in channel) {
            depth.decrementAndGet()
            try {
                p.write()
            } catch (e: Exception) {
                logger.w(TAG, "송신 실패: ${p.name}", e)
            }
            lastLatencyMs = (clock.nowNs() - p.queuedNs) / 1e6f
        }
    }

    fun close() {
        channel.close()
    }

    private companion object {
        const val TAG = "UdpWriter"
    }
}