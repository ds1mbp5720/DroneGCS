package lee.project.dronegcs.domain.port

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import lee.project.dronegcs.domain.model.command.CommandAck
import lee.project.dronegcs.domain.model.command.VehicleCommand
import lee.project.dronegcs.domain.model.command.WatchdogExpired
import lee.project.dronegcs.domain.model.config.MavlinkEndpoint
import lee.project.dronegcs.domain.model.control.StickInput
import lee.project.dronegcs.domain.model.control.VelocityBody
import lee.project.dronegcs.domain.model.vehicle.LinkStats
import lee.project.dronegcs.domain.model.vehicle.VehicleState

/** 보낸 명령·스틱·속도를 기록하고, 상태·ACK·워치독은 테스트가 넣는다. */
public class FakeVehicleGateway(initial: VehicleState = VehicleState.INITIAL) : VehicleGateway {
    public data class Sent(val command: VehicleCommand, val epoch: Long, val attempt: Int)

    public val mutableState: MutableStateFlow<VehicleState> = MutableStateFlow(initial)
    override val state: StateFlow<VehicleState> = mutableState
    override val linkStats: StateFlow<LinkStats> = MutableStateFlow(LinkStats.NONE)

    public val sent: MutableList<Sent> = mutableListOf()
    public val timedOut: MutableList<Pair<Long, VehicleCommand>> = mutableListOf()
    public var stick: StickInput? = null
        private set
    public var velocity: Pair<VelocityBody?, Long>? = null     // 마지막 setVelocity (sp, epoch)
        private set
    public var endpoint: MavlinkEndpoint? = null      // null = 끊김
        private set

    private val _acks = MutableSharedFlow<CommandAck>(extraBufferCapacity = 64)
    override val acks: Flow<CommandAck> = _acks
    private val _watchdog = MutableSharedFlow<WatchdogExpired>(extraBufferCapacity = 64)
    override val watchdog: Flow<WatchdogExpired> = _watchdog

    public suspend fun ack(ack: CommandAck) {
        _acks.emit(ack)
    }

    public suspend fun expire(event: WatchdogExpired) {
        _watchdog.emit(event)
    }

    override suspend fun connect(endpoint: MavlinkEndpoint) {
        this.endpoint = endpoint
    }

    override suspend fun disconnect() {
        endpoint = null
    }

    override fun send(command: VehicleCommand, epoch: Long, attempt: Int) {
        sent += Sent(command, epoch, attempt)
    }

    override fun commandTimedOut(epoch: Long, command: VehicleCommand) {
        timedOut += epoch to command
    }

    override fun setStick(input: StickInput?) {
        stick = input
    }

    override fun setVelocity(sp: VelocityBody?, epoch: Long) {
        velocity = sp to epoch
    }
}