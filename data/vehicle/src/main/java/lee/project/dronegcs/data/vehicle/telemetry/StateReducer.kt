package lee.project.dronegcs.data.vehicle.telemetry

import com.divpundir.mavlink.api.MavMessage
import com.divpundir.mavlink.definitions.common.Attitude
import com.divpundir.mavlink.definitions.common.CurrentMode
import com.divpundir.mavlink.definitions.common.EstimatorStatus
import com.divpundir.mavlink.definitions.common.ExtendedSysState
import com.divpundir.mavlink.definitions.standard.GlobalPositionInt
import com.divpundir.mavlink.definitions.common.GpsRawInt
import com.divpundir.mavlink.definitions.common.HomePosition
import com.divpundir.mavlink.definitions.common.LocalPositionNed
import com.divpundir.mavlink.definitions.common.Statustext
import com.divpundir.mavlink.definitions.common.SysStatus
import com.divpundir.mavlink.definitions.minimal.Heartbeat
import lee.project.dronegcs.domain.model.vehicle.Home
import lee.project.dronegcs.domain.model.vehicle.LandedState
import lee.project.dronegcs.domain.model.vehicle.Vec3
import lee.project.dronegcs.domain.model.vehicle.VehicleState

/**
 * MAVLink 메시지 → VehicleState. 모드는 CURRENT_MODE 가 1순위 — 이 링크에서 한 번이라도 받았으면 HEARTBEAT 의 모드는 쓰지 않는다.
 * 링크 수립마다 resetSession(). 한 스레드(수신)에서만 부른다.
 * (확인) 생성 코드의 필드 이름·타입 (UInt·UByte·MavEnumValue)
 */
internal class StateReducer(private val rtf: RtfEstimator = RtfEstimator()) {
    private var currentModeSeen = false

    fun resetSession() {
        currentModeSeen = false
        rtf.reset()
    }

    fun reduce(s: VehicleState, msg: MavMessage<*>, nowNs: Long): VehicleState = when (msg) {
        is Heartbeat -> s.copy(
            armed = msg.baseMode.value and MAV_MODE_FLAG_SAFETY_ARMED != 0u,
            failsafe = msg.systemStatus.value == MAV_STATE_CRITICAL,
            mode = if (currentModeSeen) s.mode else ModeDecoder.flightMode(msg.customMode),
            lastHeartbeatNs = nowNs,
        )
        is CurrentMode -> {
            currentModeSeen = true
            s.copy(
                mode = ModeDecoder.flightMode(msg.customMode),
                intendedMode = msg.intendedCustomMode.takeIf { it != 0u }?.let(ModeDecoder::flightMode),   // 0 = 모름
            )
        }
        is ExtendedSysState -> s.copy(landed = landed(msg.landedState.value))
        is LocalPositionNed -> s.copy(
            localNed = Vec3(msg.x, msg.y, msg.z), velocityNed = Vec3(msg.vx, msg.vy, msg.vz), lastLocalPositionNs = nowNs,
        )
        is Attitude -> s.copy(
            yawRad = msg.yaw, lastAttitudeNs = nowNs, attitudeTimeBootMs = msg.timeBootMs.toLong(),
            rtf = rtf.update(msg.timeBootMs.toLong(), nowNs),
        )
        is EstimatorStatus -> s.copy(positionValid = msg.flags.value and ESTIMATOR_POS_HORIZ_REL != 0u)
        is SysStatus -> s.copy(batteryPct = msg.batteryRemaining.toInt().takeIf { it >= 0 }, prearmOk = prearm(msg))
        is GpsRawInt -> s.copy(gpsFixType = msg.fixType.value.toInt(), satellites = msg.satellitesVisible.toInt().takeIf { it != 255 })
        is HomePosition -> s.copy(home = Home(Vec3(msg.x, msg.y, msg.z), amslM = msg.altitude / 1000.0))
        is GlobalPositionInt -> s.copy(altitudeRelM = msg.relativeAlt / 1000f, altitudeAmslM = msg.alt / 1000.0)
        is Statustext -> s.copy(statusText = msg.text)
        else -> s
    }

    /** 비트를 지원하지 않으면(present 에 없음) null. */
    private fun prearm(msg: SysStatus): Boolean? {
        if (msg.onboardControlSensorsPresent.value and MAV_SYS_STATUS_PREARM_CHECK == 0u) return null
        return msg.onboardControlSensorsHealth.value and MAV_SYS_STATUS_PREARM_CHECK != 0u
    }

    private fun landed(v: UInt): LandedState = when (v) {
        1u -> LandedState.ON_GROUND
        2u -> LandedState.IN_AIR
        3u -> LandedState.TAKING_OFF
        4u -> LandedState.LANDING
        else -> LandedState.UNKNOWN
    }

    private companion object {
        const val MAV_MODE_FLAG_SAFETY_ARMED = 128u
        const val MAV_STATE_CRITICAL = 5u
        const val ESTIMATOR_POS_HORIZ_REL = 8u
        const val MAV_SYS_STATUS_PREARM_CHECK = 0x10000000u
    }
}