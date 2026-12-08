package lee.project.dronegcs.data.vehicle.send

import com.divpundir.mavlink.api.MavEnumValue
import com.divpundir.mavlink.definitions.common.CommandLong
import com.divpundir.mavlink.definitions.common.MavCmd
import lee.project.dronegcs.core.mavlink.px4.Px4CustomMode
import lee.project.dronegcs.core.mavlink.px4.Px4Mode
import lee.project.dronegcs.domain.model.command.VehicleCommand
import lee.project.dronegcs.domain.model.vehicle.FlightMode
import lee.project.dronegcs.domain.model.vehicle.Home

/** VehicleCommand → COMMAND_LONG (§6 명령 표). 보낼 수 없는 명령은 IllegalArgumentException. */
internal object CommandEncoder {
    private const val CUSTOM_MODE_ENABLED = 1f     // MAV_MODE_FLAG_CUSTOM_MODE_ENABLED (§6)

    /** command id — ACK FIFO 의 키도 이것. Hold·RTL 은 모드 명령이다(§6 표에 별도 명령 없음). */
    fun commandOf(command: VehicleCommand): MavCmd = when (command) {
        VehicleCommand.Arm, VehicleCommand.Disarm -> MavCmd.COMPONENT_ARM_DISARM
        is VehicleCommand.Takeoff -> MavCmd.NAV_TAKEOFF
        VehicleCommand.Land -> MavCmd.NAV_LAND
        VehicleCommand.Hold, VehicleCommand.ReturnToLaunch, is VehicleCommand.SetMode -> MavCmd.DO_SET_MODE
    }

    fun encode(
        command: VehicleCommand,
        attempt: Int,
        home: Home?,
        targetSystem: Int,
        targetComponent: Int
    ): CommandLong {
        val base = CommandLong(
            targetSystem = targetSystem.toUByte(),
            targetComponent = targetComponent.toUByte(),
            command = MavEnumValue.of(commandOf(command)),
            confirmation = attempt.coerceIn(0, 255).toUByte(),
        )
        // (확인) 생성 메시지가 data class 라 copy 가 있다
        return when (command) {
            VehicleCommand.Arm -> base.copy(param1 = 1f)
            VehicleCommand.Disarm -> base.copy(param1 = 0f)
            // param7 = AMSL. home 을 아직 못 받았으면 NaN → PX4 MIS_TAKEOFF_ALT. yaw·위도·경도 NaN = 현재 값 (§6)
            is VehicleCommand.Takeoff -> base.copy(
                param4 = Float.NaN, param5 = Float.NaN, param6 = Float.NaN,
                param7 = home?.let { (it.amslM + command.relativeAltM).toFloat() } ?: Float.NaN,
            )

            VehicleCommand.Land -> base.copy(
                param4 = Float.NaN,
                param5 = Float.NaN,
                param6 = Float.NaN
            )

            VehicleCommand.Hold -> setMode(base, Px4Mode.AUTO_LOITER)
            VehicleCommand.ReturnToLaunch -> setMode(base, Px4Mode.AUTO_RTL)
            is VehicleCommand.SetMode -> setMode(base, px4Mode(command.mode))
        }
    }

    private fun setMode(base: CommandLong, mode: Px4Mode): CommandLong {
        val (main, sub) = Px4CustomMode.encode(mode)
        return base.copy(
            param1 = CUSTOM_MODE_ENABLED,
            param2 = main.toFloat(),
            param3 = sub.toFloat()
        )
    }

    /** 앱 FlightMode → 보낼 PX4 모드 (ModeDecoder 의 역방향). OTHER 는 보낼 수 없다. */
    private fun px4Mode(mode: FlightMode): Px4Mode = when (mode) {
        FlightMode.MANUAL -> Px4Mode.MANUAL
        FlightMode.STABILIZED -> Px4Mode.STABILIZED
        FlightMode.ACRO -> Px4Mode.ACRO
        FlightMode.ALTITUDE -> Px4Mode.ALTCTL
        FlightMode.POSITION -> Px4Mode.POSCTL
        FlightMode.HOLD -> Px4Mode.AUTO_LOITER
        FlightMode.MISSION -> Px4Mode.AUTO_MISSION
        FlightMode.RTL -> Px4Mode.AUTO_RTL
        FlightMode.LAND -> Px4Mode.AUTO_LAND
        FlightMode.TAKEOFF -> Px4Mode.AUTO_TAKEOFF
        FlightMode.OFFBOARD -> Px4Mode.OFFBOARD
        FlightMode.OTHER -> throw IllegalArgumentException("보낼 수 없는 모드: $mode")
    }
}