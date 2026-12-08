package lee.project.dronegcs.data.vehicle.ack

import com.divpundir.mavlink.api.MavEnumValue
import com.divpundir.mavlink.definitions.common.MavCmd
import com.divpundir.mavlink.definitions.common.MavResult
import lee.project.dronegcs.core.mavlink.transport.UdpTransport
import lee.project.dronegcs.domain.model.command.CommandAck
import lee.project.dronegcs.domain.model.command.CommandResult
import lee.project.dronegcs.domain.model.command.VehicleCommand
import lee.project.dronegcs.domain.model.vehicle.FlightMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import com.divpundir.mavlink.definitions.common.CommandAck as MavCommandAck

// §15 「게이트웨이 ACK FIFO」 행 + §6 ACK 처리 (기대값 출처)
// | 상황                                              | 기대
// | OFFBOARD 송신 직후 POSCTL 송신 → ACK 2개          | 1번째 = OFFBOARD 항목·Ambiguous(대기 2개), 2번째 = POSCTL 항목·Accepted
// | 앞 명령(Hold) 유실 + 뒤 명령(RTL) 의 ACK          | Hold 항목에 붙고 Ambiguous
// | 다른 command id 는 따로 센다                      | ARM ACK 는 Accepted
// | 재전송(attempt ≥ 1)                               | 같은 항목 갱신 → Ambiguous 아님
// | IN_PROGRESS → ACCEPTED                            | InProgress(항목 유지) → Accepted
// | commandTimedOut 직후 늦은 ACK                     | Ambiguous (묘비, 2s 정각까지)
// | 묘비 2s 넘은 뒤 ACK (대기 없음)                   | 버림
// | 묘비 중 새 명령 송신 → ACK 2개                    | 묘비 쪽 Ambiguous, 새 명령 Accepted
// | ACK 없이 10s (commandTimedOut 안 부름)            | 그 뒤 ACK 는 Accepted — 묘비는 commandTimedOut 으로만
// | target 이 앱(245/190)이 아님                      | 버림
// | GATEWAY_EPOCH Hold 대기 중 actor POSCTL 송신      | 각자 FIFO — 둘 다 Ambiguous 아님
// | DENIED                                            | Rejected
class AckMatcherTest {
    private val s = 1_000_000_000L
    private val m = AckMatcher()
    private val offboard = VehicleCommand.SetMode(FlightMode.OFFBOARD)
    private val posctl = VehicleCommand.SetMode(FlightMode.POSITION)

    private fun ack(
        cmd: MavCmd = MavCmd.DO_SET_MODE,
        result: MavResult = MavResult.ACCEPTED,
        targetSystem: UByte = UdpTransport.GCS_SYSTEM_ID,
    ) = MavCommandAck(
        command = MavEnumValue.of(cmd),
        result = MavEnumValue.of(result),
        targetSystem = targetSystem,
        targetComponent = UdpTransport.GCS_COMPONENT_ID,
    )   // (확인) 필드 이름

    @Test
    fun 늦게_온_OFFBOARD_ACK는_OFFBOARD_항목에_붙는다() {
        m.sent(1, offboard, 0)
        m.sent(2, posctl, 0)
        assertEquals(CommandAck(1, offboard, CommandResult.Ambiguous), m.onAck(ack(), 0))
        assertEquals(CommandAck(2, posctl, CommandResult.Accepted), m.onAck(ack(), 0))
    }

    @Test
    fun 앞_명령_유실_뒤_명령_ACK는_Ambiguous() {
        m.sent(1, VehicleCommand.Hold, 0)
        m.sent(1, VehicleCommand.ReturnToLaunch, 0)
        assertEquals(CommandAck(1, VehicleCommand.Hold, CommandResult.Ambiguous), m.onAck(ack(), 0))
    }

    @Test
    fun 다른_command_id는_따로_센다() {
        m.sent(1, VehicleCommand.Hold, 0)
        m.sent(1, VehicleCommand.Arm, 0)
        assertEquals(
            CommandAck(1, VehicleCommand.Arm, CommandResult.Accepted),
            m.onAck(ack(MavCmd.COMPONENT_ARM_DISARM), 0)
        )
    }

    @Test
    fun 재전송은_같은_항목이라_Ambiguous가_아니다() {
        m.sent(1, posctl, 0)
        m.sent(1, posctl, 1)
        m.sent(1, posctl, 2)
        assertEquals(CommandAck(1, posctl, CommandResult.Accepted), m.onAck(ack(), 0))
        assertNull(m.onAck(ack(), 0))
    }

    @Test
    fun IN_PROGRESS는_항목을_남긴다() {
        m.sent(1, VehicleCommand.Arm, 0)
        val arm = MavCmd.COMPONENT_ARM_DISARM
        assertEquals(
            CommandAck(1, VehicleCommand.Arm, CommandResult.InProgress),
            m.onAck(ack(arm, MavResult.IN_PROGRESS), 0)
        )
        assertEquals(
            CommandAck(1, VehicleCommand.Arm, CommandResult.Accepted),
            m.onAck(ack(arm), 0)
        )
    }

    @Test
    fun Timeout_직후_늦은_ACK는_묘비라_Ambiguous_2s_정각까지() {
        m.sent(1, offboard, 0)
        m.timedOut(1, offboard, nowNs = 10 * s)
        assertEquals(CommandAck(1, offboard, CommandResult.Ambiguous), m.onAck(ack(), 12 * s))
    }

    @Test
    fun 묘비는_2s_넘으면_사라진다() {
        m.sent(1, offboard, 0)
        m.timedOut(1, offboard, nowNs = 10 * s)
        assertNull(m.onAck(ack(), 12 * s + 1))
    }

    @Test
    fun 묘비_중_새_명령은_늦은_ACK_다음에_붙는다() {
        m.sent(1, VehicleCommand.Hold, 0)
        m.timedOut(1, VehicleCommand.Hold, nowNs = 0)
        m.sent(2, VehicleCommand.ReturnToLaunch, 0)
        assertEquals(
            CommandAck(1, VehicleCommand.Hold, CommandResult.Ambiguous),
            m.onAck(ack(), s / 2)
        )
        assertEquals(
            CommandAck(2, VehicleCommand.ReturnToLaunch, CommandResult.Accepted),
            m.onAck(ack(), s / 2)
        )
    }

    @Test
    fun 묘비는_commandTimedOut으로만_생긴다() {
        m.sent(1, offboard, 0)
        assertEquals(CommandAck(1, offboard, CommandResult.Accepted), m.onAck(ack(), 10 * s))
    }

    @Test
    fun 앱이_대상이_아닌_ACK는_버린다() {
        m.sent(1, offboard, 0)
        assertNull(m.onAck(ack(targetSystem = 255u), 0))
        assertEquals(CommandAck(1, offboard, CommandResult.Accepted), m.onAck(ack(), 0))
    }

    @Test
    fun 대기_항목이_없으면_버린다() {
        assertNull(m.onAck(ack(), 0))
    }

    @Test
    fun GATEWAY_EPOCH는_actor와_별도_FIFO() {
        m.sent(AckMatcher.GATEWAY_EPOCH, VehicleCommand.Hold, 0)
        m.sent(7, posctl, 0)
        assertEquals(
            CommandAck(
                AckMatcher.GATEWAY_EPOCH,
                VehicleCommand.Hold,
                CommandResult.Accepted
            ), m.onAck(ack(), 0)
        )
        assertEquals(CommandAck(7, posctl, CommandResult.Accepted), m.onAck(ack(), 0))
    }

    @Test
    fun DENIED는_Rejected() {
        m.sent(1, VehicleCommand.Arm, 0)
        assertEquals(
            CommandAck(1, VehicleCommand.Arm, CommandResult.Rejected("DENIED")),
            m.onAck(ack(MavCmd.COMPONENT_ARM_DISARM, MavResult.DENIED), 0),
        )
    }
}