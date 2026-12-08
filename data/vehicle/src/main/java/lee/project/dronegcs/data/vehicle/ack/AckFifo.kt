package lee.project.dronegcs.data.vehicle.ack

import lee.project.dronegcs.domain.model.command.VehicleCommand

/** 대기 송신 항목. seq = 처음 보낸 순서 (재전송해도 그대로). */
internal data class AckEntry(val epoch: Long, val command: VehicleCommand, val seq: Long)

/** command id 별 대기 송신 FIFO (§6 ACK 처리). 기한이 없다 — 기다림은 actor. 동기화는 AckMatcher 가 한다. */
internal class AckFifo {
    private val byId = HashMap<UInt, ArrayDeque<AckEntry>>()

    fun add(id: UInt, entry: AckEntry) {
        byId.getOrPut(id) { ArrayDeque() }.addLast(entry)
    }

    fun head(id: UInt): AckEntry? = byId[id]?.firstOrNull()

    fun size(id: UInt): Int = byId[id]?.size ?: 0

    fun find(id: UInt, epoch: Long, command: VehicleCommand): AckEntry? =
        byId[id]?.firstOrNull { it.epoch == epoch && it.command == command }

    fun remove(id: UInt, entry: AckEntry) {
        byId[id]?.remove(entry)
    }

    fun clear() {
        byId.clear()
    }
}