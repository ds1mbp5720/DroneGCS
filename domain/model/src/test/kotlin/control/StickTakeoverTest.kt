package control

import lee.project.dronegcs.domain.model.control.StickTakeover
import lee.project.dronegcs.domain.model.vehicle.FlightMode
import lee.project.dronegcs.domain.model.vehicle.LandedState
import lee.project.dronegcs.domain.model.vehicle.VehicleState
import org.junit.Assert.assertEquals
import org.junit.Test

// 기대값 출처: §5 StickTakeover, §9 «스틱 개입 규칙» — 데드존 10%, 착륙 중(LAND 모드·LANDING) 30%, 위치 유효 → POSCTL·무효 → ALTCTL
class StickTakeoverTest {
    private val inAir = VehicleState.INITIAL.copy(mode = FlightMode.POSITION, landed = LandedState.IN_AIR)

    @Test
    fun 데드존은_평소_10퍼센트() = assertEquals(0.10f, StickTakeover.deadzone(landing = false), 0f)

    @Test
    fun 데드존은_착륙_중_30퍼센트() = assertEquals(0.30f, StickTakeover.deadzone(landing = true), 0f)

    @Test
    fun LAND_모드면_착륙_중_데드존() = assertEquals(0.30f, StickTakeover.deadzone(inAir.copy(mode = FlightMode.LAND)), 0f)

    @Test
    fun LANDING_상태면_착륙_중_데드존() = assertEquals(0.30f, StickTakeover.deadzone(inAir.copy(landed = LandedState.LANDING)), 0f)

    @Test
    fun 공중_POSITION_은_평소_데드존() = assertEquals(0.10f, StickTakeover.deadzone(inAir), 0f)

    @Test
    fun 위치_유효면_POSITION() = assertEquals(FlightMode.POSITION, StickTakeover.mode(positionOk = true))

    @Test
    fun 위치_무효면_ALTITUDE() = assertEquals(FlightMode.ALTITUDE, StickTakeover.mode(positionOk = false))
}