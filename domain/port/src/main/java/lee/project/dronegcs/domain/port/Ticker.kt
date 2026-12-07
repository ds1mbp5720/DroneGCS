package lee.project.dronegcs.domain.port

import kotlinx.coroutines.flow.SharedFlow

/**
 * 공용 20Hz 틱. 게이트웨이 송신과 MissionEngine 틱이 같은 신호를 받는다 (§12).
 * actor 와 독립이라 actor 가 멈춰도 계속 돈다. 값 = 틱 시각 (Clock 기준 ns).
 */
public interface Ticker {
    public val ticks: SharedFlow<Long>
}