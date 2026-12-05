package lee.project.dronegcs.domain.model.vehicle

import org.junit.Assert.assertEquals
import org.junit.Test

class FlightModeTest {
    @Test
    fun 스틱_제어_계열은_MANUAL_STABILIZED_ACRO_ALTITUDE_POSITION_뿐() {
        val expected = setOf(FlightMode.MANUAL, FlightMode.STABILIZED, FlightMode.ACRO, FlightMode.ALTITUDE, FlightMode.POSITION)
        assertEquals(expected, FlightMode.entries.filter { it.isStickControl }.toSet())
    }
}