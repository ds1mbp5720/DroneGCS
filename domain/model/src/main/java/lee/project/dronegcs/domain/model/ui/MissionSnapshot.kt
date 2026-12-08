package lee.project.dronegcs.domain.model.ui

import lee.project.dronegcs.domain.model.control.StickTakeover

// §5 화면 계약 값 — authority 의 내부 타입을 그대로 싣지 않는다

public enum class Authority { DISCONNECTED, IDLE, MANUAL, PX4_AUTO, ENTERING, AI_TRACK }

/** 준비 1s → 모드 전환 → 확인 (§9·§13.3). */
public enum class EnteringStage { PREFEED, MODE_SWITCH, CONFIRM }

/** 표적 상실 단계: 미탐지 1s 정지 → 5s 회전 탐색 → 15s Hold (§10·§13.6). */
public enum class LostStage { STOPPED, SEARCHING }

public data class TrackingInfo(
    val targetId: Int,
    val sizeRatio: Float,           // 현재 bbox 높이 ÷ targetHeight (§13.6 크기 막대)
    val lostStage: LostStage?,      // null = 탐지 중
    val lostRemainingMs: Long?,     // Hold 까지 남은 시간 (§13.6·§13.9). null = 상실 아님
    val altitudeOutOfBand: Boolean, // 추적 고도 2~3m 밖 (§11)
    val edgeGuard: Boolean,         // 가장자리 보호 중 (§11)
)

/** §13.4 — 사용자에게는 진행·완료·실패류만 보인다. */
public enum class Phase { IN_PROGRESS, DONE, FAILED, NOT_APPLIED, CANCELLED, SENT_UNCONFIRMED }

public data class CommandProgress(val action: FlightAction, val phase: Phase, val reason: String?)

public data class MissionSnapshot(
    val authority: Authority,
    val airborne: Boolean,
    val availableActions: Map<FlightAction, Availability>,
    val progress: List<CommandProgress>,
    val enteringStage: EnteringStage?,
    val exitWait: Boolean,
    val deadzone: Float,
    val disarmedTouches: Set<Long>,   // 무장 해제된 touchSeq (§9)
    val takeoverEdgeCount: Long,                                                   // 개입 엣지마다 +1 (UI 햅틱)
    val selectedTargetId: Int?,
    val tracking: TrackingInfo?,
    val warnings: List<Warning>,
) {
    public companion object {
        public val INITIAL: MissionSnapshot = MissionSnapshot(
            authority = Authority.DISCONNECTED,
            airborne = false,
            availableActions = emptyMap(),
            progress = emptyList(),
            enteringStage = null,
            exitWait = false,
            deadzone = StickTakeover.deadzone(landing = false),
            disarmedTouches = emptySet(),
            takeoverEdgeCount = 0L,
            selectedTargetId = null,
            tracking = null,
            warnings = emptyList(),
        )
    }
}