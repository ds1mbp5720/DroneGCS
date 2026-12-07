package lee.project.dronegcs.data.vehicle.telemetry

import lee.project.dronegcs.core.mavlink.px4.Px4CustomMode
import lee.project.dronegcs.core.mavlink.px4.Px4Mode
import lee.project.dronegcs.domain.model.vehicle.FlightMode

/** PX4 모드 → 앱 FlightMode (§6 표의 오른쪽 열). else 없이 전부 적어 Px4Mode 가 늘면 컴파일에서 걸린다. */
internal object ModeDecoder {
    fun flightMode(customMode: UInt): FlightMode = when (Px4CustomMode.decode(customMode)) {
        Px4Mode.MANUAL -> FlightMode.MANUAL
        Px4Mode.ALTCTL -> FlightMode.ALTITUDE
        Px4Mode.POSCTL, Px4Mode.POSCTL_SLOW -> FlightMode.POSITION
        Px4Mode.AUTO_TAKEOFF, Px4Mode.AUTO_VTOL_TAKEOFF -> FlightMode.TAKEOFF
        Px4Mode.AUTO_LOITER -> FlightMode.HOLD
        Px4Mode.AUTO_MISSION -> FlightMode.MISSION
        Px4Mode.AUTO_RTL -> FlightMode.RTL
        Px4Mode.AUTO_LAND, Px4Mode.AUTO_PRECLAND -> FlightMode.LAND
        Px4Mode.ACRO -> FlightMode.ACRO
        Px4Mode.OFFBOARD -> FlightMode.OFFBOARD
        Px4Mode.STABILIZED -> FlightMode.STABILIZED
        Px4Mode.POSCTL_ORBIT, Px4Mode.AUTO_READY, Px4Mode.AUTO_FOLLOW_TARGET, Px4Mode.AUTO_EXTERNAL,
        Px4Mode.AUTO_GUIDED_COURSE, Px4Mode.RATTITUDE_LEGACY, Px4Mode.TERMINATION, Px4Mode.ALTITUDE_CRUISE,
        Px4Mode.UNKNOWN -> FlightMode.OTHER
    }
}