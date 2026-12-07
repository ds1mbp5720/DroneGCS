package lee.project.dronegcs.data.vehicle

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import lee.project.dronegcs.data.vehicle.link.MavlinkSession
import lee.project.dronegcs.data.vehicle.thread.DedicatedThreads
import lee.project.dronegcs.data.vehicle.tick.SharedTicker
import lee.project.dronegcs.domain.model.config.MavlinkEndpoint
import lee.project.dronegcs.domain.model.vehicle.LinkState
import lee.project.dronegcs.domain.model.vehicle.VehicleState
import lee.project.dronegcs.domain.port.Clock
import lee.project.dronegcs.domain.port.Logger
import lee.project.dronegcs.domain.port.Ticker
import lee.project.dronegcs.domain.port.VehicleGateway
import lee.project.dronegcs.domain.portui.ConnectionControl
import lee.project.dronegcs.domain.portui.VehicleTelemetry

/**
 * 공개 조립점 하나. :app 이 @Provides @Singleton 으로 만들고 속성을 꺼낸다.
 * 내부 클래스는 internal 그대로, 생성자 호출로 조립한다 (DI 애너테이션 없음).
 */
public class VehicleStack(clock: Clock, logger: Logger) {
    private val threads = DedicatedThreads()
    private val scope = CoroutineScope(SupervisorJob())
    private val sharedTicker = SharedTicker(clock, threads.ticker, scope)
    private val session = MavlinkSession(clock, logger, threads, sharedTicker, scope)

    public val ticker: Ticker = sharedTicker
    public val gateway: VehicleGateway = session

    public val telemetry: VehicleTelemetry = object : VehicleTelemetry {
        override val state: StateFlow<VehicleState> = session.state
    }

    public val connection: ConnectionControl = object : ConnectionControl {
        override val state: StateFlow<LinkState> =
            session.state.map { it.link }.stateIn(scope, SharingStarted.Eagerly, LinkState.DISCONNECTED)
        override val error: StateFlow<String?> = session.error
        override suspend fun connect(endpoint: MavlinkEndpoint) = session.connect(endpoint)
        override suspend fun disconnect() = session.disconnect()
    }
}