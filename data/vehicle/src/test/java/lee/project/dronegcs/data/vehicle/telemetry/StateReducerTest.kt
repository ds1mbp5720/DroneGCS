package lee.project.dronegcs.data.vehicle.telemetry

import com.divpundir.mavlink.api.MavBitmaskValue
import com.divpundir.mavlink.api.MavEnumValue
import com.divpundir.mavlink.connection.BufferedMavConnection
import com.divpundir.mavlink.definitions.common.CommonDialect
import com.divpundir.mavlink.definitions.common.CurrentMode
import com.divpundir.mavlink.definitions.common.EstimatorStatus
import com.divpundir.mavlink.definitions.common.ExtendedSysState
import com.divpundir.mavlink.definitions.common.GpsRawInt
import com.divpundir.mavlink.definitions.common.HomePosition
import com.divpundir.mavlink.definitions.common.LocalPositionNed
import com.divpundir.mavlink.definitions.common.SysStatus
import com.divpundir.mavlink.definitions.minimal.Heartbeat
import lee.project.dronegcs.domain.model.vehicle.FlightMode
import lee.project.dronegcs.domain.model.vehicle.LandedState
import lee.project.dronegcs.domain.model.vehicle.Vec3
import lee.project.dronegcs.domain.model.vehicle.VehicleState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.EOFException

class StateReducerTest {
    private val s0 = VehicleState.INITIAL
    private fun mode(main: Int, sub: Int = 0): UInt = ((main shl 16) or (sub shl 24)).toUInt()
    private fun hb(customMode: UInt, armed: Boolean = false, status: UInt = 4u) = Heartbeat(
        customMode = customMode,
        baseMode = MavBitmaskValue.fromValue(if (armed) 128u + 1u else 1u),
        systemStatus = MavEnumValue.fromValue(status),
    )

    @Test
    fun 하트비트_시동_failsafe_모드() {
        val s = StateReducer().reduce(s0, hb(mode(3), armed = true, status = 5u), nowNs = 7)
        assertTrue(s.armed)
        assertTrue(s.failsafe)                    // MAV_STATE_CRITICAL
        assertEquals(FlightMode.POSITION, s.mode)
        assertEquals(7L, s.lastHeartbeatNs)
    }

    @Test
    fun CURRENT_MODE_를_받으면_하트비트_모드는_쓰지_않는다() {
        val r = StateReducer()
        var s = r.reduce(s0, CurrentMode(customMode = mode(4, 5), intendedCustomMode = mode(3)), 1)
        assertEquals(FlightMode.RTL, s.mode)
        assertEquals(FlightMode.POSITION, s.intendedMode)      // 실제 ≠ 의도 → failsafe 중
        s = r.reduce(s, hb(mode(3)), 2)
        assertEquals(FlightMode.RTL, s.mode)
        r.resetSession()                                         // 링크 재수립 → 다시 하트비트로
        assertEquals(FlightMode.POSITION, r.reduce(s, hb(mode(3)), 3).mode)
    }

    @Test
    fun 착지_상태() {
        val r = StateReducer()
        assertEquals(LandedState.ON_GROUND, r.reduce(s0, ExtendedSysState(landedState = MavEnumValue.fromValue(1u)), 0).landed)
        assertEquals(LandedState.TAKING_OFF, r.reduce(s0, ExtendedSysState(landedState = MavEnumValue.fromValue(3u)), 0).landed)
        assertEquals(LandedState.UNKNOWN, r.reduce(s0, ExtendedSysState(landedState = MavEnumValue.fromValue(0u)), 0).landed)
    }

    @Test
    fun 위치와_위치추정_유효() {
        val r = StateReducer()
        val s = r.reduce(s0, LocalPositionNed(x = 1f, y = 2f, z = -3f, vx = 0.1f), 9)
        assertEquals(Vec3(1f, 2f, -3f), s.localNed)
        assertEquals(9L, s.lastLocalPositionNs)
        assertTrue(r.reduce(s0, EstimatorStatus(flags = MavBitmaskValue.fromValue(8u or 2u)), 0).positionValid)
        assertFalse(r.reduce(s0, EstimatorStatus(flags = MavBitmaskValue.fromValue(2u)), 0).positionValid)
    }

    @Test
    fun SYS_STATUS_배터리와_prearm() {
        val r = StateReducer()
        val bit = 0x10000000u
        val ok = r.reduce(s0, SysStatus(
            onboardControlSensorsPresent = MavBitmaskValue.fromValue(bit),
            onboardControlSensorsHealth = MavBitmaskValue.fromValue(bit),
            batteryRemaining = 78,
        ), 0)
        assertEquals(78, ok.batteryPct)
        assertEquals(true, ok.prearmOk)
        val notReady = r.reduce(s0, SysStatus(onboardControlSensorsPresent = MavBitmaskValue.fromValue(bit), batteryRemaining = -1), 0)
        assertEquals(false, notReady.prearmOk)
        assertNull(notReady.batteryPct)                         // -1 = 모름
        assertNull(r.reduce(s0, SysStatus(), 0).prearmOk)       // 비트 미지원
    }

    @Test
    fun GPS_와_홈() {
        val r = StateReducer()
        val g = r.reduce(s0, GpsRawInt(fixType = MavEnumValue.fromValue(3u), satellitesVisible = 11u), 0)
        assertEquals(3, g.gpsFixType)
        assertEquals(11, g.satellites)
        assertNull(r.reduce(s0, GpsRawInt(satellitesVisible = 255u), 0).satellites)
        val h = r.reduce(s0, HomePosition(x = 0f, y = 0f, z = 0f, altitude = 15_000), 0)
        assertEquals(15.0, h.home!!.amslM, 1e-9)
    }

    @Test
    fun PX4_모드_표_전체가_FlightMode_로() {
        // §6 표의 오른쪽 열. 기대값은 표에서 옮겼다
        val table = mapOf(
            mode(1) to FlightMode.MANUAL, mode(2) to FlightMode.ALTITUDE,
            mode(3, 0) to FlightMode.POSITION, mode(3, 1) to FlightMode.OTHER, mode(3, 2) to FlightMode.POSITION,
            mode(4, 1) to FlightMode.OTHER, mode(4, 2) to FlightMode.TAKEOFF, mode(4, 3) to FlightMode.HOLD,
            mode(4, 4) to FlightMode.MISSION, mode(4, 5) to FlightMode.RTL, mode(4, 6) to FlightMode.LAND,
            mode(4, 8) to FlightMode.OTHER, mode(4, 9) to FlightMode.LAND, mode(4, 10) to FlightMode.TAKEOFF,
            mode(4, 11) to FlightMode.OTHER, mode(4, 19) to FlightMode.OTHER,
            mode(5) to FlightMode.ACRO, mode(6) to FlightMode.OFFBOARD, mode(7) to FlightMode.STABILIZED,
            mode(8) to FlightMode.OTHER, mode(10) to FlightMode.OTHER, mode(11) to FlightMode.OTHER,
        )
        for ((custom, expected) in table) assertEquals("custom_mode $custom", expected, ModeDecoder.flightMode(custom))
    }
}