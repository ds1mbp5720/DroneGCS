package lee.project.dronegcs.domain.port

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import lee.project.dronegcs.domain.model.command.CommandAck
import lee.project.dronegcs.domain.model.command.VehicleCommand
import lee.project.dronegcs.domain.model.command.WatchdogExpired
import lee.project.dronegcs.domain.model.config.MavlinkEndpoint
import lee.project.dronegcs.domain.model.control.StickInput
import lee.project.dronegcs.domain.model.control.VelocityBody
import lee.project.dronegcs.domain.model.vehicle.LinkStats
import lee.project.dronegcs.domain.model.vehicle.VehicleState

/** 기체 링크 (§5). 안전 모드는 A2-07 에서 더한다. */
public interface VehicleGateway {
    public val state: StateFlow<VehicleState>
    public suspend fun connect(endpoint: MavlinkEndpoint)
    public suspend fun disconnect()

    // 명령은 fire-and-forget: 1회 송신하고 바로 돌아온다. 결과는 acks 로, 재전송·Timeout 은 actor 의 타이머 이벤트로
    public fun send(
        command: VehicleCommand,
        epoch: Long,
        attempt: Int = 0
    )   // attempt → COMMAND_LONG confirmation

    //   attempt ≥ 1 은 같은 (epoch, command) 대기 항목을 갱신한다
    public fun commandTimedOut(
        epoch: Long,
        command: VehicleCommand
    )          // actor 의 최종 Timeout 통지. 묘비는 이 호출로만 생긴다

    public val acks: Flow<CommandAck>        // epoch·command 는 command id 별 대기 송신 FIFO 의 가장 오래된 항목에서 채운다 (§6)
    public fun setStick(input: StickInput?)  // null = 중립. 연결 중에는 MANUAL_CONTROL 을 항상 20Hz 송신
    public fun setVelocity(
        sp: VelocityBody?,
        epoch: Long
    )   // 값 송신은 Entering·AiTrack·Offboard 이탈 대기에서만. null = 송신 중지

    //   250ms 미갱신 → 0 / 1s → WatchdogExpired / 1.5s → 송신 중지, 그 뒤 같은 epoch 거부
    public val watchdog: Flow<WatchdogExpired>  // MissionEngine actor 가 구독
    public val linkStats: StateFlow<LinkStats>     // RTT·CURRENT_MODE 나이·송신 FIFO 길이·송신 지연 (진단 화면)
}