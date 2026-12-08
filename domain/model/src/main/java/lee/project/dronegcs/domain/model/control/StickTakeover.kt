package lee.project.dronegcs.domain.model.control

import lee.project.dronegcs.domain.model.vehicle.FlightMode
import lee.project.dronegcs.domain.model.vehicle.LandedState
import lee.project.dronegcs.domain.model.vehicle.VehicleState

/** 스틱 개입의 단일 출처 — actor 와 UI 표시가 같이 쓴다 (§5·§9 «스틱 개입 규칙»). */
public object StickTakeover {
    public fun deadzone(landing: Boolean): Float = if (landing) 0.30f else 0.10f

    /** landing = LAND 모드 ∨ LANDING (§5). 안전 모드 UI 도 이 값을 VehicleState 에서 그대로 쓴다(§13.3). */
    public fun deadzone(vehicle: VehicleState): Float =
        deadzone(vehicle.mode == FlightMode.LAND || vehicle.landed == LandedState.LANDING)

    /** positionOk = positionValid ∧ 다시 얻은 뒤 1s 경과 (§9). */
    public fun mode(positionOk: Boolean): FlightMode =
        if (positionOk) FlightMode.POSITION else FlightMode.ALTITUDE
}