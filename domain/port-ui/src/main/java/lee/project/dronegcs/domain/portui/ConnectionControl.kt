package lee.project.dronegcs.domain.portui

import kotlinx.coroutines.flow.StateFlow
import lee.project.dronegcs.domain.model.config.MavlinkEndpoint
import lee.project.dronegcs.domain.model.vehicle.LinkState

public interface ConnectionControl {
    public val state: StateFlow<LinkState>
    public val error: StateFlow<String?>          // 마지막 연결 실패 사유(포트 사용 중 등). 새 연결 때 지운다
    public suspend fun connect(endpoint: MavlinkEndpoint)
    public suspend fun disconnect()
}