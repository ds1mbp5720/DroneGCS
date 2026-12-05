package lee.project.dronegcs.core.mavlink.px4

import org.junit.Assert.assertEquals
import org.junit.Test

/** §6 custom_mode 매핑 표 전체. 기대값은 표에서 옮겼다 — 구현에서 만들지 않는다. */
class Px4CustomModeTest {
    private fun packed(main: Int, sub: Int): UInt = ((main shl 16) or (sub shl 24)).toUInt()

    @Test
    fun 표의_모든_행() {
        val table = listOf(
            Triple(1, 0, Px4Mode.MANUAL), Triple(2, 0, Px4Mode.ALTCTL),
            Triple(3, 0, Px4Mode.POSCTL), Triple(3, 1, Px4Mode.POSCTL_ORBIT), Triple(3, 2, Px4Mode.POSCTL_SLOW),
            Triple(4, 1, Px4Mode.AUTO_READY), Triple(4, 2, Px4Mode.AUTO_TAKEOFF), Triple(4, 3, Px4Mode.AUTO_LOITER),
            Triple(4, 4, Px4Mode.AUTO_MISSION), Triple(4, 5, Px4Mode.AUTO_RTL), Triple(4, 6, Px4Mode.AUTO_LAND),
            Triple(4, 8, Px4Mode.AUTO_FOLLOW_TARGET), Triple(4, 9, Px4Mode.AUTO_PRECLAND), Triple(4, 10, Px4Mode.AUTO_VTOL_TAKEOFF),
            Triple(4, 11, Px4Mode.AUTO_EXTERNAL), Triple(4, 18, Px4Mode.AUTO_EXTERNAL), Triple(4, 19, Px4Mode.AUTO_GUIDED_COURSE),
            Triple(5, 0, Px4Mode.ACRO), Triple(6, 0, Px4Mode.OFFBOARD), Triple(7, 0, Px4Mode.STABILIZED),
            Triple(8, 0, Px4Mode.RATTITUDE_LEGACY), Triple(10, 0, Px4Mode.TERMINATION), Triple(11, 0, Px4Mode.ALTITUDE_CRUISE),
        )
        for ((main, sub, mode) in table) assertEquals("main $main sub $sub", mode, Px4CustomMode.decode(packed(main, sub)))
    }

    @Test
    fun 모르는_값은_UNKNOWN() {
        assertEquals(Px4Mode.UNKNOWN, Px4CustomMode.decode(packed(9, 0)))
        assertEquals(Px4Mode.UNKNOWN, Px4CustomMode.decode(packed(4, 7)))
        assertEquals(Px4Mode.UNKNOWN, Px4CustomMode.decode(packed(0, 0)))
    }

    @Test
    fun 보낼_때_ORBIT_은_POSCTL_나머지는_그대로() {
        assertEquals(3 to 0, Px4CustomMode.encode(Px4Mode.POSCTL_ORBIT))
        assertEquals(3 to 2, Px4CustomMode.encode(Px4Mode.POSCTL_SLOW))
        assertEquals(4 to 3, Px4CustomMode.encode(Px4Mode.AUTO_LOITER))
        assertEquals(6 to 0, Px4CustomMode.encode(Px4Mode.OFFBOARD))
    }

    @Test(expected = IllegalArgumentException::class)
    fun UNKNOWN_은_보낼_수_없다() {
        Px4CustomMode.encode(Px4Mode.UNKNOWN)
    }
}