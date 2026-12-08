package lee.project.dronegcs.domain.model.ui

import lee.project.dronegcs.domain.model.config.SafetyLimits
import lee.project.dronegcs.domain.model.vehicle.VehicleState

/** §13.9 경고 알림. strong = 강(긴 진동 3번 + 경보음), 아니면 약. */
public enum class AlertKind(public val strong: Boolean) {
    PX4_FAILSAFE(true), LINK_LOST(true), BATTERY_LOW(false), HOLD_IMMINENT(false),
}

/** 경고 알림의 엣지·10s 반복 억제·배터리 히스테리시스 (§13.9). 순수 함수 — AlertPlayer 는 결과를 재생만 한다. */
public object AlertGate {
    public data class State(
        val active: Set<AlertKind>,             // 직전 호출에 조건이 참이던 알림 (엣지 판정, 배터리 제외)
        val lastPlayedNs: Map<AlertKind, Long>,
        val batteryArmed: Boolean,              // 시작 또는 BATTERY_REARM_PCT 이상을 본 뒤 true
    ) {
        public companion object {
            public val INITIAL: State = State(emptySet(), emptyMap(), batteryArmed = true)
        }
    }

    public const val REPEAT_SUPPRESS_NS: Long = 10_000_000_000L
    public const val HOLD_IMMINENT_MS: Long = 5_000L
    public const val BATTERY_REARM_PCT: Int =
        SafetyLimits.MIN_BATTERY_PCT + 2     // 27% — 경계 오르내림 반복 방지

    /** 반환: (새 상태, 지금 울릴 알림). 강이 하나라도 있으면 약은 건너뛴다. */
    public fun next(
        state: State,
        head: StatusHead,
        vehicle: VehicleState,
        snapshot: MissionSnapshot,
        nowNs: Long,
    ): Pair<State, List<AlertKind>> {
        val kinds = head.warnings.map { it.kind }.toSet()       // 13.3 배너와 같은 술어 — 따로 판정하지 않는다
        val remaining = snapshot.tracking?.lostRemainingMs
        val active = buildSet {
            if (WarningKind.PX4_FAILSAFE in kinds) add(AlertKind.PX4_FAILSAFE)
            if (WarningKind.LINK_LOST in kinds) add(AlertKind.LINK_LOST)
            if (snapshot.authority == Authority.AI_TRACK && remaining != null && remaining <= HOLD_IMMINENT_MS) add(
                AlertKind.HOLD_IMMINENT
            )
        }
        val battery = vehicle.batteryPct
        val batteryEdge =
            state.batteryArmed && battery != null && battery < SafetyLimits.MIN_BATTERY_PCT
        val batteryArmed = when {
            batteryEdge -> false
            battery != null && battery >= BATTERY_REARM_PCT -> true
            else -> state.batteryArmed
        }
        val edges =
            active - state.active + (if (batteryEdge) setOf(AlertKind.BATTERY_LOW) else emptySet())
        val due = AlertKind.entries.filter { k ->
            k in edges && state.lastPlayedNs[k].let { it == null || nowNs - it >= REPEAT_SUPPRESS_NS }
        }
        val play = if (due.any { it.strong }) due.filter { it.strong } else due
        return State(
            active,
            state.lastPlayedNs + play.associateWith { nowNs },
            batteryArmed
        ) to play
    }
}