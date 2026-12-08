package lee.project.dronegcs.domain.model.vehicle

public data class VehicleState(
    val link: LinkState,
    val armed: Boolean,
    val mode: FlightMode,
    val landed: LandedState,
    val intendedMode: FlightMode?,      // CURRENT_MODE.intended_custom_mode (실제 ≠ 의도 → failsafe·폴백 중)
    val localNed: Vec3?,
    val velocityNed: Vec3?,
    val yawRad: Float?,
    val positionValid: Boolean,         // ESTIMATOR_STATUS flags 의 POS_HORIZ_REL(8) — 필요조건일 뿐, 최종 근거는 명령 거부 (§5)
    val failsafe: Boolean,              // HEARTBEAT.system_status == MAV_STATE_CRITICAL (1Hz 라 늦다)
    val rtf: Float?,                    // ATTITUDE.time_boot_ms 증가량 ÷ 폰 단조 시계 (5s 창). null = ATTITUDE 미수신
    val lastLocalPositionNs: Long,
    val lastAttitudeNs: Long,
    val attitudeTimeBootMs: Long,       // 가상 탐지의 시각 정렬용
    val altitudeRelM: Float?,
    val altitudeAmslM: Double?,
    val home: Home?,
    val batteryPct: Int?,
    val lastHeartbeatNs: Long,
    val statusText: String?,
    val gpsFixType: Int?,               // GPS_RAW_INT fix_type — 시동 준비 칩 표시용(§13.10), 판정에 쓰지 않는다
    val satellites: Int?,               // GPS_RAW_INT satellites_visible
    val prearmOk: Boolean?,             // SYS_STATUS health 의 PREARM_CHECK 비트. null = 미수신·비트 미지원
) {
    /** PX4 failsafe 중 = HEARTBEAT CRITICAL ∨ 실제 ≠ 의도 (§9) — 경고(StatusHead)·ControlAuthority 의 단일 출처. */
    public val px4Failsafe: Boolean get() = failsafe || (intendedMode != null && intendedMode != mode)

    /** 공중 확정 = TAKING_OFF·IN_AIR·LANDING (§9 전이 표 머리말) — 전이 엣지·완료 판정. */
    public val airborne: Boolean
        get() = landed == LandedState.TAKING_OFF || landed == LandedState.IN_AIR || landed == LandedState.LANDING

    /** 지상 확정 = ON_GROUND. */
    public val onGround: Boolean get() = landed == LandedState.ON_GROUND

    /** 공중일 수 있음 = 지상 확정이 아님(UNKNOWN 포함) — STOP·화면 유지처럼 안전 쪽으로 볼 때. */
    public val maybeAirborne: Boolean get() = !onGround

    /** 목표 관측 = 실제 == 목표 ∧ 의도 == 목표 (§9). 의도가 없으면(CURRENT_MODE 미수신) 실제만 본다. */
    public fun isIn(target: FlightMode): Boolean =
        mode == target && (intendedMode ?: mode) == target

    public companion object {
        public val INITIAL: VehicleState = VehicleState(
            link = LinkState.DISCONNECTED,
            armed = false,
            mode = FlightMode.OTHER,
            landed = LandedState.UNKNOWN,
            intendedMode = null,
            localNed = null,
            velocityNed = null,
            yawRad = null,
            positionValid = false,
            failsafe = false,
            rtf = null,
            lastLocalPositionNs = 0L,
            lastAttitudeNs = 0L,
            attitudeTimeBootMs = 0L,
            altitudeRelM = null,
            altitudeAmslM = null,
            home = null,
            batteryPct = null,
            lastHeartbeatNs = 0L,
            statusText = null,
            gpsFixType = null,
            satellites = null,
            prearmOk = null,
        )
    }
}