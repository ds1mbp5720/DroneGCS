package lee.project.dronegcs.domain.model.command

import lee.project.dronegcs.domain.model.vehicle.FlightMode

// §5 — 명령은 fire-and-forget, 결과는 CommandAck 로 돌아온다
public sealed interface VehicleCommand {
    public data object Arm : VehicleCommand
    public data object Disarm : VehicleCommand
    public data class Takeoff(val relativeAltM: Float) :
        VehicleCommand   // 구현이 home AMSL + 상대고도로 바꿔 param7 에 넣는다

    public data object Land : VehicleCommand
    public data object Hold : VehicleCommand
    public data object ReturnToLaunch : VehicleCommand
    public data class SetMode(val mode: FlightMode) :
        VehicleCommand      // POSITION·ALTITUDE·OFFBOARD 등
}

public sealed interface CommandResult {
    public data object Accepted : CommandResult
    public data class Rejected(val reason: String) : CommandResult
    public data object Timeout : CommandResult
    public data object InProgress : CommandResult     // MAV_RESULT_IN_PROGRESS → actor 가 대기 기한만 늘린다
    public data object Ambiguous :
        CommandResult      // 같은 command id 대기 항목 2개 이상·늦은 ACK — 결과로 쓰지 않는다
}

public data class CommandAck(
    val epoch: Long,
    val command: VehicleCommand,
    val result: CommandResult
)

public data class WatchdogExpired(val epoch: Long)