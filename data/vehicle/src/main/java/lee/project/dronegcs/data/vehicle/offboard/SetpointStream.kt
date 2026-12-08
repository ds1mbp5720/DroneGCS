package lee.project.dronegcs.data.vehicle.offboard

import com.divpundir.mavlink.api.MavBitmaskValue
import com.divpundir.mavlink.api.MavEnumValue
import com.divpundir.mavlink.definitions.common.SetPositionTargetLocalNed
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import lee.project.dronegcs.domain.model.command.WatchdogExpired
import lee.project.dronegcs.domain.model.control.VelocityBody

/**
 * Offboard setpoint 송신 (§6). 값을 보내는 상태(Entering·AiTrack·이탈 대기)는 actor 가 정한다 — 그 밖에서는 setVelocity(null).
 * 틱마다 워치독을 거친 값을 SET_POSITION_TARGET_LOCAL_NED 로 바꾼다.
 */
internal class SetpointStream(private val watchdog: SetpointWatchdog = SetpointWatchdog()) {
    private val _expired = MutableSharedFlow<WatchdogExpired>(extraBufferCapacity = 8)
    val expired: SharedFlow<WatchdogExpired> = _expired.asSharedFlow()

    fun set(sp: VelocityBody?, epoch: Long): Boolean = watchdog.set(sp, epoch)

    /** 보낼 값 (null = 보내지 않음). 상대를 몰라 못 보내도 워치독 단계는 진행한다. */
    fun onTick(nowNs: Long): VelocityBody? {
        val t = watchdog.onTick(nowNs)
        t.expired?.let { _expired.tryEmit(it) }
        return t.send
    }

    companion object {
        private const val MAV_FRAME_BODY_NED = 8u      // yaw 로만 회전 (§6)
        private const val TYPE_MASK = 0x05C7u          // 위치·가속·yaw 무시, vx·vy·vz·yaw_rate 사용 (§6)

        fun message(
            sp: VelocityBody,
            targetSystem: Int,
            targetComponent: Int
        ): SetPositionTargetLocalNed =
            SetPositionTargetLocalNed(
                targetSystem = targetSystem.toUByte(),
                targetComponent = targetComponent.toUByte(),
                coordinateFrame = MavEnumValue.fromValue(MAV_FRAME_BODY_NED),   // (확인) fromValue
                typeMask = MavBitmaskValue.fromValue(TYPE_MASK),
                vx = sp.forward, vy = sp.right, vz = sp.down,
                yawRate = sp.yawRate,
            )   // (확인) 필드 이름
    }
}