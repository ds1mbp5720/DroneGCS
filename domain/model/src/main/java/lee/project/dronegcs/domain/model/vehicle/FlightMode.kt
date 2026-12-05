package lee.project.dronegcs.domain.model.vehicle

public enum class FlightMode {
    MANUAL, STABILIZED, ACRO, ALTITUDE, POSITION,       // ← 스틱 제어 계열 (§9)
    HOLD, MISSION, RTL, LAND, TAKEOFF, OFFBOARD, OTHER;

    public val isStickControl: Boolean
        get() = when (this) {
            MANUAL, STABILIZED, ACRO, ALTITUDE, POSITION -> true
            HOLD, MISSION, RTL, LAND, TAKEOFF, OFFBOARD, OTHER -> false
        }
}