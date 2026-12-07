package lee.project.dronegcs.domain.portui

import kotlinx.coroutines.flow.StateFlow
import lee.project.dronegcs.domain.model.vehicle.VehicleState

/** 텔레메트리는 판단 로직을 거치지 않는다 — 상태 띠가 직접 그린다 (§13). */
public interface VehicleTelemetry {
    public val state: StateFlow<VehicleState>
}