package lee.project.dronegcs.domain.model.vehicle

public enum class FlightMode {
    MANUAL, STABILIZED, ACRO, ALTITUDE, POSITION,       // ← 스틱 제어 계열 (§9)
    HOLD, MISSION, RTL, LAND, TAKEOFF, OFFBOARD, OTHER;

    public val isStickControl: Boolean
        get() = when (this) {
            MANUAL, STABILIZED, ACRO, ALTITUDE, POSITION -> true
            HOLD, MISSION, RTL, LAND, TAKEOFF, OFFBOARD, OTHER -> false
        }

    /** 화면 표시명 — PX4 명칭 (§6 표·§13.2·§13.7: POSCTL·ALTCTL). 상태 띠·배너·안내 문구의 단일 출처. */
    public val px4Name: String
        get() = when (this) {
            MANUAL -> "MANUAL"
            STABILIZED -> "STABILIZED"
            ACRO -> "ACRO"
            ALTITUDE -> "ALTCTL"
            POSITION -> "POSCTL"
            HOLD -> "HOLD"
            MISSION -> "MISSION"
            RTL -> "RTL"
            LAND -> "LAND"
            TAKEOFF -> "TAKEOFF"
            OFFBOARD -> "OFFBOARD"
            OTHER -> "기타"
        }
}