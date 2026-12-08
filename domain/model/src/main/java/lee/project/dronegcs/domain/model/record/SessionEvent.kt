package lee.project.dronegcs.domain.model.record

import lee.project.dronegcs.domain.model.command.CommandAck
import lee.project.dronegcs.domain.model.command.VehicleCommand
import lee.project.dronegcs.domain.model.decision.EntryDecision
import lee.project.dronegcs.domain.model.decision.SafetyDecision
import lee.project.dronegcs.domain.model.perception.DetectionBatch
import lee.project.dronegcs.domain.model.ui.Authority
import lee.project.dronegcs.domain.model.vehicle.VehicleState

/** 세션 기록 한 줄 — SessionRecorder 가 JSON Lines 로 쓴다. 리플레이는 상태·탐지를 다시 넣는다 (§14). */
public sealed interface SessionEvent {
    public val atNs: Long

    public data class VehicleSampled(override val atNs: Long, val state: VehicleState) :
        SessionEvent          // 10Hz

    public data class DetectionsSeen(override val atNs: Long, val batch: DetectionBatch) :
        SessionEvent

    public data class AuthorityChanged(
        override val atNs: Long,
        val from: Authority,
        val to: Authority
    ) : SessionEvent

    public data class EntryJudged(override val atNs: Long, val decision: EntryDecision) :
        SessionEvent

    public data class SafetyJudged(override val atNs: Long, val decision: SafetyDecision) :
        SessionEvent

    public data class CommandSent(
        override val atNs: Long,
        val epoch: Long,
        val command: VehicleCommand,
        val attempt: Int
    ) : SessionEvent

    public data class CommandResolved(override val atNs: Long, val ack: CommandAck) : SessionEvent
}