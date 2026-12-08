package lee.project.dronegcs.domain.model.ui

import lee.project.dronegcs.domain.model.config.SafetyLimits
import lee.project.dronegcs.domain.model.control.SafeMode
import lee.project.dronegcs.domain.model.vehicle.FlightMode
import lee.project.dronegcs.domain.model.vehicle.LinkState
import lee.project.dronegcs.domain.model.vehicle.VehicleState

/**
 * 권한 칩·경고 목록·안전 모드 합성 (§13.3). 비행 화면 매퍼·AppShell 미니 띠·AlertGate 가 같이 쓴다.
 * 화면 공중·공중 잠금(airborne·airLock)도 여기 하나 — 연결·진단 화면이 같이 쓴다.
 * warnings 는 배너 순서로 정렬된 전체 목록(합성에 들어간 경고도 남긴다 — AlertGate 엣지용).
 * otherWarnings = 배너에 합쳐지지 않은 나머지 개수.
 */
public data class StatusHead(
    val authority: Authority,
    val warnings: List<Warning>,
    val otherWarnings: Int
) {
    public val banner: Warning? get() = warnings.firstOrNull()

    public companion object {
        private const val SAFE = "앱 판단 로직 정지"
        private const val ATTITUDE_TEXT = "자세 모드 — 스로틀 가운데 = 추력 약 50%"
        private const val IN_FLIGHT = "비행 중"
        private val ATTITUDE_MODES =
            setOf(FlightMode.STABILIZED, FlightMode.ACRO, FlightMode.MANUAL)   // §9
        private val VEHICLE_KINDS = setOf(
            WarningKind.SAFE_MODE,
            WarningKind.LINK_LOST,
            WarningKind.PX4_FAILSAFE,
            WarningKind.ATTITUDE_MODE
        )

        public fun of(
            snapshot: MissionSnapshot,
            vehicle: VehicleState,
            safeMode: SafeMode?,
            nowNs: Long
        ): StatusHead {
            if (safeMode == null) {
                val all = (vehicleWarnings(vehicle, nowNs, judgments = false) +
                        snapshot.warnings.filter { it.kind !in VEHICLE_KINDS }).sortedBy { it.kind.ordinal }
                return StatusHead(snapshot.authority, all, (all.size - 1).coerceAtLeast(0))
            }
            // 안전 모드: 멈춘 스냅샷은 쓰지 않고 VehicleState·SafeMode 로만 (§13.3 안전 모드 행)
            val rest = vehicleWarnings(vehicle, nowNs, judgments = true)
            val kinds = rest.map { it.kind }.toSet()
            val stickDirect = safeMode.stickDirect(vehicle.mode)
            val tail = when {
                stickDirect -> "스틱 조종은 계속됩니다"
                safeMode.acked -> "STOP·착륙만 동작합니다"
                else -> "STOP만 동작합니다"
            }
            val linkLost = WarningKind.LINK_LOST in kinds
            val failsafe = WarningKind.PX4_FAILSAFE in kinds
            val attitude = WarningKind.ATTITUDE_MODE in kinds
            val main = when {
                linkLost -> "$SAFE + 링크 끊김 ${
                    secondsSince(
                        vehicle.lastHeartbeatNs,
                        nowNs
                    )
                }초 — 입력이 기체에 닿는지 알 수 없습니다"

                failsafe && stickDirect -> "$SAFE · PX4 ${vehicle.mode.px4Name} · $tail"
                failsafe -> "$SAFE · PX4 ${vehicle.mode.px4Name} 진행 중 — $tail"
                else -> "$SAFE — $tail"
            }
            val text = if (attitude) "$main · $ATTITUDE_TEXT" else main
            val merged = listOf(linkLost, failsafe, attitude).count { it }
            return StatusHead(
                safeChip(vehicle),
                listOf(Warning(WarningKind.SAFE_MODE, text, safeMode.sinceNs)) + rest,
                rest.size - merged
            )
        }

        /**
         * 화면이 보는 공중 (§12·§13.3 안전 모드 행) — 비행 화면·AppShell·연결·진단 화면 공통.
         * 정상이면 스냅샷, 안전 모드면 VehicleState.maybeAirborne(UNKNOWN 포함), 링크가 없으면 마지막 기억(스냅샷).
         */
        public fun airborne(
            snapshot: MissionSnapshot,
            vehicle: VehicleState,
            safeMode: SafeMode?
        ): Boolean =
            if (safeMode == null || vehicle.link != LinkState.CONNECTED) snapshot.airborne else vehicle.maybeAirborne

        /**
         * 공중 잠금 동작(DISCONNECT·SELECT_SOURCE·EXPORT_LOG, §13.1). 정상이면 availableActions 그대로(없으면 null),
         * 안전 모드면 [airborne] 으로: 공중이면 멈춘 사유(없으면 "비행 중"), 지상이면 활성 (§13.3 안전 모드 행).
         */
        public fun airLock(
            action: FlightAction,
            snapshot: MissionSnapshot,
            vehicle: VehicleState,
            safeMode: SafeMode?
        ): Availability? {
            val frozen = snapshot.availableActions[action]
            return when {
                safeMode == null -> frozen
                airborne(snapshot, vehicle, safeMode) -> frozen as? Availability.Disabled
                    ?: Availability.Disabled(IN_FLIGHT)

                else -> Availability.Enabled
            }
        }

        /** VehicleState 로 만들 수 있는 경고. judgments = 안전 모드에서 판단 로직 대신 위치·텔레메트리·RTF 도 다시 만든다. */
        private fun vehicleWarnings(
            v: VehicleState,
            nowNs: Long,
            judgments: Boolean
        ): List<Warning> = buildList {
            if (v.link == LinkState.LOST) {
                add(
                    Warning(
                        WarningKind.LINK_LOST,
                        "링크 끊김 ${secondsSince(v.lastHeartbeatNs, nowNs)}초",
                        v.lastHeartbeatNs
                    )
                )
            }
            // failsafe·모드 경고는 연결 중에만 — 링크가 끊기면 그 값이 낡았다(§13.3, 안전 모드 경로도 이 목록을 쓴다)
            if (v.link == LinkState.CONNECTED) {
                val intended = v.intendedMode?.takeIf { it != v.mode }
                if (v.px4Failsafe) {
                    val text =
                        "PX4 failsafe: ${v.statusText ?: v.mode.px4Name}" + (intended?.let { " · 의도 모드 ${it.px4Name}" }
                            ?: "")
                    add(Warning(WarningKind.PX4_FAILSAFE, text, v.lastHeartbeatNs))
                }
                if (v.mode in ATTITUDE_MODES) add(
                    Warning(
                        WarningKind.ATTITUDE_MODE,
                        ATTITUDE_TEXT,
                        v.lastHeartbeatNs
                    )
                )
            }
            if (judgments && v.link == LinkState.CONNECTED) {
                if (!v.positionValid) add(
                    Warning(
                        WarningKind.POSITION_INVALID,
                        "위치 추정 없음",
                        v.lastHeartbeatNs
                    )
                )
                if (nowNs - v.lastLocalPositionNs > SafetyLimits.TELEMETRY_STALE_MS * 1_000_000L) {
                    add(Warning(WarningKind.TELEMETRY_STALE, "텔레메트리 지연", v.lastLocalPositionNs))
                }
                val rtf = v.rtf
                if (rtf != null && rtf < SafetyLimits.MIN_RTF) {
                    add(Warning(WarningKind.RTF_LOW, "시뮬레이터가 느림 — 자동 추적 불가", v.lastAttitudeNs))
                }
            }
        }

        /** 안전 모드 권한 칩은 멈춘 스냅샷이 아니라 VehicleState 로 (§13.3). */
        private fun safeChip(v: VehicleState): Authority = when {
            v.link != LinkState.CONNECTED -> Authority.DISCONNECTED
            v.onGround -> Authority.IDLE                        // UNKNOWN 은 지상으로 보지 않는다(maybeAirborne)
            v.mode.isStickControl -> Authority.MANUAL
            else -> Authority.PX4_AUTO
        }

        private fun secondsSince(sinceNs: Long, nowNs: Long): Long =
            (nowNs - sinceNs).coerceAtLeast(0L) / 1_000_000_000L
    }
}