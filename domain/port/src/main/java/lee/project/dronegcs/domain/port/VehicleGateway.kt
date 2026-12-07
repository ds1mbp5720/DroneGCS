package lee.project.dronegcs.domain.port

import kotlinx.coroutines.flow.StateFlow
import lee.project.dronegcs.domain.model.config.MavlinkEndpoint
import lee.project.dronegcs.domain.model.vehicle.LinkStats
import lee.project.dronegcs.domain.model.vehicle.VehicleState

/** 기체 링크. 지금은 연결·상태만 — 명령·스틱·Offboard·안전 모드는 A2 에서 (§5). */
public interface VehicleGateway {
    public val state: StateFlow<VehicleState>
    public val linkStats: StateFlow<LinkStats>     // RTT·CURRENT_MODE 나이·송신 FIFO 길이·송신 지연 (진단 화면)
    public suspend fun connect(endpoint: MavlinkEndpoint)
    public suspend fun disconnect()
}