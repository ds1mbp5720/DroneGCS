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

/** 공용 20Hz ticker (위상은 여기 한 곳). 한 주기 넘게 밀리면 몰아 내지 않고 지금부터 다시 맞춘다. */
internal class SharedTicker(
    private val clock: Clock,
    dispatcher: CoroutineDispatcher,
    scope: CoroutineScope,
) : Ticker {
    private val _ticks = MutableSharedFlow<Long>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    override val ticks: SharedFlow<Long> = _ticks.asSharedFlow()

    init {
        scope.launch(dispatcher) {
            var next = clock.nowNs()
            while (isActive) {
                next += PERIOD_NS
                val waitNs = next - clock.nowNs()
                if (waitNs > 0) delay(waitNs / 1_000_000) else if (-waitNs > PERIOD_NS) next = clock.nowNs()
                _ticks.tryEmit(clock.nowNs())
            }
        }
    }

    companion object {
        const val PERIOD_NS = 50_000_000L
    }
}