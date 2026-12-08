package lee.project.dronegcs.domain.model.ui

/**
 * 배너 순서 = 선언 순서 (§13.3: 앱이 지금 하는 동작이 큰 것이 위). 배터리는 배너가 아니라 상태 띠 칸.
 * LINK_LOST·PX4_FAILSAFE·ATTITUDE_MODE 는 StatusHead 가 VehicleState 에서 만들고, SAFE_MODE 는 SafeMode 에서 만든다.
 * MissionSnapshot.warnings 에는 판단 로직의 경고(POSITION_INVALID 이하)만 싣는다.
 */
public enum class WarningKind {
    SAFE_MODE, LINK_LOST, PX4_FAILSAFE, ATTITUDE_MODE,
    POSITION_INVALID, TELEMETRY_STALE, VIDEO_STALL, RTF_LOW,
}

public data class Warning(val kind: WarningKind, val text: String, val sinceNs: Long)