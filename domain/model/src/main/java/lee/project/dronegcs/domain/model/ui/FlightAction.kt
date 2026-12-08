package lee.project.dronegcs.domain.model.ui

import lee.project.dronegcs.domain.model.control.PadInput

/** 비행 버튼 + 화면 잠금 동작 (§4.3·§13.2 슬롯 표). 취소·추적 중지는 HOLD 다. */
public enum class FlightAction {
    ARM, DISARM, TAKEOFF, HOLD, START_TRACKING, RTL, LAND, STOP, EXIT_SAFE_MODE,
    SELECT_SOURCE, EXPORT_LOG, EDIT_CONFIG, DISCONNECT,
}

/** §9 전이 표가 단일 출처 — UI 는 그대로 그린다 (§13). */
public sealed interface Availability {
    public data object Enabled : Availability
    public data class Disabled(val reason: String) : Availability
}

/** MissionControl.submit 으로 actor 에 가는 사용자 명령 (§9 이벤트·§13.8). */
public sealed interface UserCommand {
    public val atNs: Long   // 만든 시각 — 안전 모드 복귀 때 래치 시각 이전 것을 버린다 (§9)

    public data class Arm(override val atNs: Long) : UserCommand
    public data class Disarm(override val atNs: Long) : UserCommand
    public data class Takeoff(val altM: Float, override val atNs: Long) : UserCommand
    public data class Hold(override val atNs: Long) : UserCommand
    public data class Land(override val atNs: Long) : UserCommand
    public data class Rtl(override val atNs: Long) : UserCommand
    public data class Stop(override val atNs: Long) : UserCommand
    public data class StartTracking(override val atNs: Long) : UserCommand
    public data class Stick(val left: PadInput?, val right: PadInput?, override val atNs: Long) :
        UserCommand   // 뗀 패드 = null

    public data class StickReleased(override val atNs: Long) : UserCommand
    public data class TapTarget(val trackId: Int?, override val atNs: Long) :
        UserCommand                     // null = 빈 곳

    public data class LongPressTarget(val trackId: Int, override val atNs: Long) :
        UserCommand                // 표적 변경
}