package lee.project.dronegcs.data.vehicle.tick

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import lee.project.dronegcs.domain.port.Clock
import lee.project.dronegcs.domain.port.Ticker

/**
 * 공용 20Hz ticker (위상은 여기 한 곳). 한 주기 넘게 밀리면 몰아 내지 않고 지금부터 다시 맞춘다.
 * ticks 에 MissionEngine 이 값을 넣고, 같은 틱의 sendTicks 에 게이트웨이가 TTL 을 적용해 보낸다 (§12 틱 위상).
 */
internal class SharedTicker(
    private val clock: Clock,
    dispatcher: CoroutineDispatcher,
    scope: CoroutineScope,
) : Ticker {
    private val _ticks = MutableSharedFlow<Long>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    override val ticks: SharedFlow<Long> = _ticks.asSharedFlow()
    private val _sendTicks = MutableSharedFlow<Long>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val sendTicks: SharedFlow<Long> = _sendTicks.asSharedFlow()

    init {
        scope.launch(dispatcher) {
            var next = clock.nowNs()
            while (isActive) {
                next += PERIOD_NS
                val waitNs = next - clock.nowNs()
                if (waitNs > 0) delay(waitNs / 1_000_000) else if (-waitNs > PERIOD_NS) next =
                    clock.nowNs()
                _ticks.tryEmit(clock.nowNs())
                // ponytail: 고정 오프셋 — actor 처리가 이보다 길면 그 값은 다음 틱에 나간다(TTL 250ms 안)
                delay(SEND_OFFSET_MS)
                _sendTicks.tryEmit(clock.nowNs())
            }
        }
    }

    companion object {
        const val PERIOD_NS = 50_000_000L
        private const val SEND_OFFSET_MS = 10L
    }
}