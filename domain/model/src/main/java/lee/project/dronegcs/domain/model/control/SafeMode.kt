package lee.project.dronegcs.domain.model.control

import lee.project.dronegcs.domain.model.vehicle.FlightMode

// §5 — 게이트웨이 안전 모드 래치. null = 정상
public data class SafeMode(
    val fenceEpoch: Long, val sinceNs: Long, val acked: Boolean, val lastActorAliveNs: Long,
    val canExit: Boolean,       // acked ∧ actorAlive 신선 ∧ STOP 진행 중 아님 — 게이트웨이가 계산(UI 가 다시 계산하지 않는다)
    val stop: StopPhase?,
) {
    /** rawStick 통과·"직접 조종 중"의 단일 술어 — 관측 모드가 스틱 계열 ∧ STOP 진행 중 아님 (§5·§13.3 stickDirect). */
    public fun stickDirect(mode: FlightMode): Boolean =
        mode.isStickControl && stop?.inProgress != true
}

/** 안전 모드 STOP 진행: HoldSent → Done, 또는 LandSent(사유) → Done, 재전송을 다 써도 미관측이면 Unconfirmed (§5). */
public sealed interface StopPhase {
    /** Done 전(HoldSent·LandSent)은 진행 중 — rawStick 중립, canExit false. */
    public val inProgress: Boolean get() = this is HoldSent || this is LandSent

    public data object HoldSent : StopPhase
    public data class LandSent(val reason: LandReason) : StopPhase
    public data class Done(val landReason: LandReason? = null) :
        StopPhase   // null = Hold 관측, 아니면 착륙으로 대체(§13.4)

    public data object Unconfirmed : StopPhase

    /** §13.3 "착륙으로 바꿨습니다(Hold 미관측·거부·위치 무효)". */
    public enum class LandReason { HOLD_NOT_OBSERVED, HOLD_REJECTED, POSITION_INVALID }
}