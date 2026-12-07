package lee.project.dronegcs.domain.port

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/** 테스트가 틱을 직접 낸다. */
public class FakeTicker : Ticker {
    private val _ticks = MutableSharedFlow<Long>(extraBufferCapacity = 64)
    override val ticks: SharedFlow<Long> = _ticks

    public suspend fun tick(nowNs: Long) {
        _ticks.emit(nowNs)
    }
}