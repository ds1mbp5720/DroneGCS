package lee.project.dronegcs.core.mavlink.transport

import com.divpundir.mavlink.api.MavFrame
import com.divpundir.mavlink.api.MavMessage
import com.divpundir.mavlink.connection.udp.UdpServerMavConnection
import com.divpundir.mavlink.definitions.common.CommonDialect

/**
 * 로컬 UDP 포트를 열고(bind), 받은 패킷의 출발지로 회신한다 — PX4 가 먼저 보낸다 (§6).
 * 프레임·CRC·시퀀스는 mavlink-kotlin 이 맡는다. (확인) 생성 패키지 com.divpundir.mavlink.definitions.<dialect>
 */
public class UdpTransport(localPort: Int) : AutoCloseable {
    private val connection = UdpServerMavConnection(localPort, CommonDialect)

    /** bind 후 첫 패킷이 올 때까지 막힌다 — 수신 스레드에서 부른다. close() 하면 예외로 빠져나온다. */
    public fun open() {
        connection.connect()
    }

    /** 블로킹 — 읽기 전용 스레드에서 부른다. close() 하면 예외로 빠져나온다.
     *  (open() 이 첫 데이터그램을 소비하므로 그 패킷은 여기로 오지 않는다 — 다음 하트비트로 연결된다) */
    public fun receive(): MavFrame<out MavMessage<*>> = connection.next()

    /** writer 스레드 하나에서만 부른다 — 시퀀스 카운터와 소켓 쓰기를 이 연결이 가진다 (§12). */
    public fun <T : MavMessage<T>> send(message: T) {
        connection.sendUnsignedV2(GCS_SYSTEM_ID, GCS_COMPONENT_ID, message)
    }

    override fun close() {
        connection.close()
    }

    public companion object {
        public const val GCS_SYSTEM_ID: UByte = 245u      // QGC(255)와 겹치지 않게
        public const val GCS_COMPONENT_ID: UByte = 190u   // MAV_COMP_ID_MISSIONPLANNER (GCS 계열)
    }
}