package lee.project.dronegcs.core.mavlink.px4

import com.divpundir.mavlink.connection.BufferedMavConnection
import com.divpundir.mavlink.definitions.common.CommonDialect
import com.divpundir.mavlink.definitions.minimal.Heartbeat
import kotlinx.coroutines.test.runTest
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.io.Closeable

/** PC SITL 에서 캡처한 HEARTBEAT 1개 (지상·POSCTL 상태에서 캡처). */
class HeartbeatParseTest {
    @Test
    fun SITL_하트비트를_풀면_custom_mode_와_system_status_가_나온다() = runTest {
        val bytes = javaClass.getResourceAsStream("/heartbeat_sitl.bin")!!.use { it.readBytes() }
        val conn = BufferedMavConnection(
            Buffer().write(bytes),
            Buffer(),
            object : Closeable {
                override fun close() {}
            },
            CommonDialect
        )
        val hb = conn.next().message as Heartbeat

        assertEquals(Px4Mode.POSCTL, Px4CustomMode.decode(hb.customMode))
        assertEquals(3u, hb.systemStatus.value)
        assertNotEquals(6u, hb.type.value)
    }
}