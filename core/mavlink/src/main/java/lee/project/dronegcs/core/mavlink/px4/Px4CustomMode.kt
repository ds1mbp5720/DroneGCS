package lee.project.dronegcs.core.mavlink.px4

/** PX4 v1.18.0 px4_custom_mode.h 의 (main, sub). 앱 FlightMode 로 옮기는 것은 data:vehicle 의 ModeDecoder. */
public enum class Px4Mode(internal val main: Int, internal val sub: Int) {
    MANUAL(1, 0), ALTCTL(2, 0),
    POSCTL(3, 0), POSCTL_ORBIT(3, 1), POSCTL_SLOW(3, 2),
    AUTO_READY(4, 1), AUTO_TAKEOFF(4, 2), AUTO_LOITER(4, 3), AUTO_MISSION(4, 4), AUTO_RTL(4, 5), AUTO_LAND(4, 6),
    AUTO_FOLLOW_TARGET(4, 8), AUTO_PRECLAND(4, 9), AUTO_VTOL_TAKEOFF(4, 10),
    AUTO_EXTERNAL(4, 11),           // EXTERNAL1~8 = sub 11~18
    AUTO_GUIDED_COURSE(4, 19),
    ACRO(5, 0), OFFBOARD(6, 0), STABILIZED(7, 0),
    RATTITUDE_LEGACY(8, 0), TERMINATION(10, 0), ALTITUDE_CRUISE(11, 0),
    UNKNOWN(-1, -1),
}

/** custom_mode 묶기·풀기 — 매핑 표는 여기 한 곳 (§6). */
public object Px4CustomMode {
    /** HEARTBEAT·CURRENT_MODE 의 custom_mode: main = bit 16..23, sub = bit 24..31. */
    public fun decode(customMode: UInt): Px4Mode =
        decode(main = ((customMode shr 16) and 0xFFu).toInt(), sub = ((customMode shr 24) and 0xFFu).toInt())

    public fun decode(main: Int, sub: Int): Px4Mode = when (main) {
        1 -> Px4Mode.MANUAL
        2 -> Px4Mode.ALTCTL
        3 -> when (sub) {
            0 -> Px4Mode.POSCTL; 1 -> Px4Mode.POSCTL_ORBIT; 2 -> Px4Mode.POSCTL_SLOW
            else -> Px4Mode.UNKNOWN
        }
        4 -> when (sub) {
            1 -> Px4Mode.AUTO_READY; 2 -> Px4Mode.AUTO_TAKEOFF; 3 -> Px4Mode.AUTO_LOITER
            4 -> Px4Mode.AUTO_MISSION; 5 -> Px4Mode.AUTO_RTL; 6 -> Px4Mode.AUTO_LAND
            8 -> Px4Mode.AUTO_FOLLOW_TARGET; 9 -> Px4Mode.AUTO_PRECLAND; 10 -> Px4Mode.AUTO_VTOL_TAKEOFF
            in 11..18 -> Px4Mode.AUTO_EXTERNAL; 19 -> Px4Mode.AUTO_GUIDED_COURSE
            else -> Px4Mode.UNKNOWN
        }
        5 -> Px4Mode.ACRO
        6 -> Px4Mode.OFFBOARD
        7 -> Px4Mode.STABILIZED
        8 -> Px4Mode.RATTITUDE_LEGACY
        10 -> Px4Mode.TERMINATION
        11 -> Px4Mode.ALTITUDE_CRUISE
        else -> Px4Mode.UNKNOWN
    }

    /**
     * MAV_CMD_DO_SET_MODE 의 (param2 = main, param3 = sub). POSCTL 의 sub 는 POSCTL·SLOW 만 받으므로 ORBIT 은 POSCTL 로.
     * 보낼 수 없는 값(UNKNOWN·EXTERNAL 묶음)은 예외.
     */
    public fun encode(mode: Px4Mode): Pair<Int, Int> = when (mode) {
        Px4Mode.POSCTL_ORBIT -> Px4Mode.POSCTL.main to Px4Mode.POSCTL.sub
        Px4Mode.UNKNOWN, Px4Mode.AUTO_EXTERNAL -> throw IllegalArgumentException("보낼 수 없는 모드: $mode")
        else -> mode.main to mode.sub
    }
}