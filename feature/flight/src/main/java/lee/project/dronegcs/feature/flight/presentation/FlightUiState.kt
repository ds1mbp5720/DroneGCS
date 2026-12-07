package lee.project.dronegcs.feature.flight.presentation

import lee.project.dronegcs.domain.model.vehicle.FlightMode
import lee.project.dronegcs.domain.model.vehicle.LinkState

/**
 * 상태 띠 값은 VehicleTelemetry 를 그대로 옮긴다 — 판단 없음 (§13). 권한·명령 칸은 MissionControl 을 붙일 때 (§13.8).
 * bbox 와 영상 프레임은 UiState 에 넣지 않는다 — 별도 flow 로 프레임 주기에 맞춰 그린다.
 */
data class FlightUiState(
    val waitingForVideo: Boolean = true,
    val link: LinkState = LinkState.DISCONNECTED,
    val mode: FlightMode = FlightMode.OTHER,
    val intendedMode: FlightMode? = null,
    val armed: Boolean = false,
    val altitudeM: Float? = null,
    val batteryPct: Int? = null,
    val linkAgeMs: Long? = null,          // 마지막 기체 하트비트 이후
    val rtf: Float? = null,
)