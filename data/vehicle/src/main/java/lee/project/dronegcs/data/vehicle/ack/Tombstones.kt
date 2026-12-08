package lee.project.dronegcs.data.vehicle.ack

/**
 * commandTimedOut 으로만 생기는 2s 묘비 (§6). 그동안 그 id 로 온 ACK 는 Ambiguous — 늦은 ACK 가 다음 명령에 붙지 않게.
 * 늦은 ACK 하나가 묘비 하나를 지운다. 동기화는 AckMatcher 가 한다.
 */
internal class Tombstones {
    private class Tomb(val entry: AckEntry, val untilNs: Long)

    private val byId = HashMap<UInt, MutableList<Tomb>>()

    fun add(id: UInt, entry: AckEntry, nowNs: Long) {
        byId.getOrPut(id) { mutableListOf() } += Tomb(entry, nowNs + TTL_NS)
    }

    /** 가장 먼저 보냈던 묘비 항목. */
    fun head(id: UInt, nowNs: Long): AckEntry? =
        live(id, nowNs)?.minByOrNull { it.entry.seq }?.entry

    fun size(id: UInt, nowNs: Long): Int = live(id, nowNs)?.size ?: 0

    fun remove(id: UInt, entry: AckEntry) {
        byId[id]?.removeAll { it.entry == entry }
    }

    fun clear() {
        byId.clear()
    }

    /** 2s 를 넘긴 묘비는 지운다 (2s 정각까지는 묘비). */
    private fun live(id: UInt, nowNs: Long): List<Tomb>? =
        byId[id]?.apply { removeAll { nowNs > it.untilNs } }

    companion object {
        const val TTL_NS = 2_000_000_000L
    }
}