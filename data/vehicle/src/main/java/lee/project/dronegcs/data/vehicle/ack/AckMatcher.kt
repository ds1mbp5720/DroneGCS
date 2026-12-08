package lee.project.dronegcs.data.vehicle.ack

import com.divpundir.mavlink.api.MavEnumValue
import com.divpundir.mavlink.definitions.common.MavResult
import lee.project.dronegcs.core.mavlink.transport.UdpTransport
import lee.project.dronegcs.data.vehicle.send.CommandEncoder
import lee.project.dronegcs.domain.model.command.CommandAck
import lee.project.dronegcs.domain.model.command.CommandResult
import lee.project.dronegcs.domain.model.command.VehicleCommand
import com.divpundir.mavlink.definitions.common.CommandAck as MavCommandAck

/**
 * COMMAND_ACK 에는 순번이 없다 → command id 별 FIFO 의 가장 오래된 항목에 붙인다 (§6 ACK 처리).
 * - 도착 때 같은 id 의 항목(묘비 포함)이 2개 이상이면 Ambiguous — 앞 명령이 유실됐을 수 있다.
 * - IN_PROGRESS 는 항목을 남긴다 — 최종 ACK 가 뒤따른다.
 * - GATEWAY_EPOCH 명령(안전 모드 emergencyStop)은 actor 와 분리된 FIFO 로 센다 (§5). 어느 쪽에 붙일지는
 *   두 FIFO 의 가장 오래된 항목 중 먼저 보낸 쪽 — PX4 는 받은 순서로 ACK 를 낸다(§6 전제).
 * 수신·actor 스레드가 같이 부른다.
 */
internal class AckMatcher {
    private class Lane {
        val fifo = AckFifo()
        val tombs = Tombstones()

        /** 이 id 로 가장 먼저 보낸 항목(대기·묘비). */
        fun oldest(id: UInt, nowNs: Long): AckEntry? =
            listOfNotNull(fifo.head(id), tombs.head(id, nowNs)).minByOrNull { it.seq }

        fun count(id: UInt, nowNs: Long): Int = fifo.size(id) + tombs.size(id, nowNs)

        fun clear() {
            fifo.clear()
            tombs.clear()
        }
    }

    private val actor = Lane()
    private val gateway = Lane()
    private var seq = 0L

    @Synchronized
    fun sent(epoch: Long, command: VehicleCommand, attempt: Int) {
        val id = CommandEncoder.commandOf(command).value      // (확인) 생성 enum 항목의 value: UInt
        val lane = laneOf(epoch)
        if (attempt >= 1 && lane.fifo.find(id, epoch, command) != null) return    // 재전송은 같은 항목
        lane.fifo.add(id, AckEntry(epoch, command, seq++))
    }

    /** actor 의 최종 Timeout — 대기 항목을 묘비로 바꾼다. 없으면(이미 ACK) 아무것도 안 한다. */
    @Synchronized
    fun timedOut(epoch: Long, command: VehicleCommand, nowNs: Long) {
        val id = CommandEncoder.commandOf(command).value
        val lane = laneOf(epoch)
        val entry = lane.fifo.find(id, epoch, command) ?: return
        lane.fifo.remove(id, entry)
        lane.tombs.add(id, entry, nowNs)
    }

    /** null = 버림 (앱 대상 아님·대기 항목 없음). */
    @Synchronized
    fun onAck(ack: MavCommandAck, nowNs: Long): CommandAck? {
        if (ack.targetSystem != UdpTransport.GCS_SYSTEM_ID || ack.targetComponent != UdpTransport.GCS_COMPONENT_ID) return null
        val id = ack.command.value
        val (lane, entry) = listOf(actor, gateway)
            .mapNotNull { l -> l.oldest(id, nowNs)?.let { l to it } }
            .minByOrNull { it.second.seq } ?: return null
        val result = resultOf(ack.result)
        val tomb = entry != lane.fifo.head(id)
        val ambiguous = tomb || lane.count(id, nowNs) >= 2
        if (result != CommandResult.InProgress) {
            if (tomb) lane.tombs.remove(id, entry) else lane.fifo.remove(id, entry)
        }
        return CommandAck(
            entry.epoch,
            entry.command,
            if (ambiguous) CommandResult.Ambiguous else result
        )
    }

    /** 링크를 접을 때 — 남은 항목의 ACK 는 오지 않는다. */
    @Synchronized
    fun clear() {
        actor.clear()
        gateway.clear()
    }

    private fun laneOf(epoch: Long): Lane = if (epoch == GATEWAY_EPOCH) gateway else actor

    companion object {
        /** 게이트웨이가 스스로 보내는 명령의 epoch (A2-07 emergencyStop). actor epoch 는 0 이상. */
        const val GATEWAY_EPOCH = -1L

        /** TEMPORARILY_REJECTED·DENIED·FAILED·UNSUPPORTED·CANCELLED 는 거부 (§6). */
        private fun resultOf(r: MavEnumValue<MavResult>): CommandResult =
            when (val e = r.entry) {   // (확인) entry: 모르는 값이면 null
                MavResult.ACCEPTED -> CommandResult.Accepted
                MavResult.IN_PROGRESS -> CommandResult.InProgress
                null -> CommandResult.Rejected("MAV_RESULT ${r.value}")
                else -> CommandResult.Rejected(e.name)
            }
    }
}