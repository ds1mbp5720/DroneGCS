package lee.project.dronegcs.core.mavlink.px4

import com.divpundir.mavlink.connection.BufferedMavConnection
import com.divpundir.mavlink.definitions.common.CommonDialect
import com.divpundir.mavlink.definitions.minimal.Heartbeat
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.io.Closeable

/** PC SITL 에서 캡처한 HEARTBEAT 1개 (지상·POSCTL 상태에서 캡처). */
class HeartbeatParseTest {
    @Test
    fun SITL_하트비트를_풀면_custom_mode_와_system_status_가_나온다() {
        val bytes = javaClass.getResourceAsStream("/heartbeat_sitl.bin")!!.use { it.readBytes() }
        // 바이트열 파서 — okio 가 테스트 클래스패스에 없으면 testImplementation(okio) 추가 (확인)
        val conn = BufferedMavConnection(
            Buffer().write(bytes),
            Buffer(),
            Closeable {}, CommonDialect)
        val hb = conn.next().message as Heartbeat

        assertEquals(Px4Mode.POSCTL, Px4CustomMode.decode(hb.customMode))
        assertEquals(3u, hb.systemStatus.value)           // MAV_STATE_STANDBY — 캡처 시점 기준
        assertNotEquals(6u, hb.type.value)                // GCS 가 아니다
    }
}