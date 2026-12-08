package vehicle

import lee.project.dronegcs.domain.model.vehicle.FlightMode
import lee.project.dronegcs.domain.model.vehicle.LandedState
import lee.project.dronegcs.domain.model.vehicle.VehicleState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.collections.iterator

class FlightModeTest {
    @Test
    fun 스틱_제어_계열은_MANUAL_STABILIZED_ACRO_ALTITUDE_POSITION_뿐() {
        val expected = setOf(FlightMode.MANUAL, FlightMode.STABILIZED, FlightMode.ACRO, FlightMode.ALTITUDE, FlightMode.POSITION)
        assertEquals(expected, FlightMode.entries.filter { it.isStickControl }.toSet())
    }

    // 기대값 출처: §6 모드 표(PX4 모드 열), §13.2 상태 띠(POSCTL·ALTCTL), §13.7 목업(POSCTL·OFFBOARD·RTL)
    // HOLD·MISSION·LAND·TAKEOFF 는 §6 의 AUTO.* 에서 접두사를 뗀 이름, OTHER 는 표시명 없음 → "기타"
    @Test
    fun 표시명은_PX4_명칭() {
        val expected = mapOf(
            FlightMode.MANUAL to "MANUAL", FlightMode.STABILIZED to "STABILIZED", FlightMode.ACRO to "ACRO",
            FlightMode.ALTITUDE to "ALTCTL", FlightMode.POSITION to "POSCTL",
            FlightMode.HOLD to "HOLD", FlightMode.MISSION to "MISSION", FlightMode.RTL to "RTL", FlightMode.LAND to "LAND",
            FlightMode.TAKEOFF to "TAKEOFF", FlightMode.OFFBOARD to "OFFBOARD", FlightMode.OTHER to "기타",
        )
        assertEquals(expected, FlightMode.entries.associateWith { it.px4Name })
    }

    // VehicleState 술어 — 기대값 출처 §5 VehicleState 주석, §9 전이 표 머리말(지상 = ON_GROUND, 공중 = TAKING_OFF·IN_AIR·LANDING,
    // UNKNOWN 은 STOP·화면 꺼짐 방지에서만 공중 쪽). armed 는 어느 술어에도 영향 없음.
    // | landed     | airborne | onGround | maybeAirborne
    // | ON_GROUND  | false    | true     | false
    // | TAKING_OFF | true     | false    | true
    // | IN_AIR     | true     | false    | true
    // | LANDING    | true     | false    | true
    // | UNKNOWN    | false    | false    | true
    @Test
    fun 착륙_상태별_공중_지상_술어는_시동과_무관() {
        val expected = mapOf(
            LandedState.ON_GROUND to Triple(false, true, false),
            LandedState.TAKING_OFF to Triple(true, false, true),
            LandedState.IN_AIR to Triple(true, false, true),
            LandedState.LANDING to Triple(true, false, true),
            LandedState.UNKNOWN to Triple(false, false, true),
        )
        assertEquals(LandedState.entries.toSet(), expected.keys)
        for ((landed, e) in expected) for (armed in listOf(false, true)) {
            val v = VehicleState.INITIAL.copy(landed = landed, armed = armed)
            assertEquals("$landed armed=$armed", e, Triple(v.airborne, v.onGround, v.maybeAirborne))
        }
    }

    // isIn — §5: 실제 == 목표 ∧ (의도 ?: 실제) == 목표
    @Test
    fun 목표_관측은_실제와_의도_모두_의도가_없으면_실제만() {
        fun v(mode: FlightMode, intended: FlightMode?) = VehicleState.INITIAL.copy(mode = mode, intendedMode = intended)
        assertTrue(v(FlightMode.HOLD, FlightMode.HOLD).isIn(FlightMode.HOLD))
        assertTrue(v(FlightMode.HOLD, null).isIn(FlightMode.HOLD))
        assertFalse(v(FlightMode.HOLD, FlightMode.POSITION).isIn(FlightMode.HOLD))   // failsafe 지연 Hold — 관측 아님 (§9)
        assertFalse(v(FlightMode.POSITION, FlightMode.HOLD).isIn(FlightMode.HOLD))
        assertFalse(v(FlightMode.POSITION, null).isIn(FlightMode.HOLD))
    }
}