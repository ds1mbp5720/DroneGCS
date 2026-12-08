package lee.project.dronegcs.domain.model.decision

import lee.project.dronegcs.domain.model.control.VelocityBody

// §5 — authority·safety·mission 이 함께 쓰는 판단 결과

public sealed interface EntryDecision {
    public data object Allow : EntryDecision
    public data class Deny(val reason: EntryDenial) : EntryDecision
}

/** §10 표의 "진입 거부" 행과 1:1 (§10.1). */
public enum class EntryDenial {
    NOT_ARMED, ON_GROUND, MODE_CHANGING,    // 상태 불일치 (비시동·지상·모드 전환 중)
    PX4_FAILSAFE, SAFE_MODE, EXIT_WAIT,     // PX4 failsafe, 안전 모드 래치, Offboard 해제 확인 중
    HOME_DISTANCE, TELEMETRY_STALE, POSITION_INVALID, BATTERY_LOW,
    VIDEO_STALL, NO_TARGET, RTF_LOW, RTF_UNKNOWN,
}

// 동시에 참이면 LAND > RTL > HOLD > ZERO_VELOCITY > Clamp > Pass (§5·§10)
public sealed interface SafetyDecision {
    public data class Pass(val sp: VelocityBody) : SafetyDecision
    public data class Clamp(val sp: VelocityBody, val why: String) : SafetyDecision
    public data class Halt(val action: HaltAction, val why: String) : SafetyDecision
}

public enum class HaltAction {
    ZERO_VELOCITY,      // AiTrack 유지, Offboard 안에서 속도 0
    HOLD, LAND, RTL,    // PX4Auto 로 넘긴다
}