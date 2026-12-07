package lee.project.dronegcs.data.vehicle.link

import lee.project.dronegcs.domain.model.vehicle.LinkState
import org.junit.Assert.assertEquals
import org.junit.Test

class MavlinkSessionTest {
    private val s = 1_000_000_000L

    @Test
    fun 하트비트가_3초_넘게_없으면_LOST() {
        assertEquals(LinkState.LOST, MavlinkSession.linkAfter(LinkState.CONNECTED, lastHeartbeatNs = 10 * s, nowNs = 13 * s + 1))
    }

    @Test
    fun 시간3초_이내면_CONNECTED_유지() {
        assertEquals(LinkState.CONNECTED, MavlinkSession.linkAfter(LinkState.CONNECTED, 10 * s, 13 * s))
    }

    @Test
    fun 연결_시도_중이나_이미_LOST_면_그대로() {
        assertEquals(LinkState.CONNECTING, MavlinkSession.linkAfter(LinkState.CONNECTING, 0, 100 * s))
        assertEquals(LinkState.LOST, MavlinkSession.linkAfter(LinkState.LOST, 0, 100 * s))
    }
}