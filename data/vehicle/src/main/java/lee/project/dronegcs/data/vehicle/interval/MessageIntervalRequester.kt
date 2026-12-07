package lee.project.dronegcs.data.vehicle.interval

import com.divpundir.mavlink.api.MavEnumValue
import com.divpundir.mavlink.definitions.common.CommandLong
import com.divpundir.mavlink.definitions.common.MavCmd
import lee.project.dronegcs.data.vehicle.send.UdpWriter

/**
 * MAV_CMD_SET_MESSAGE_INTERVAL(511) — 링크가 수립될 때마다 (PX4 재시작이면 요청이 초기화된다, §6).
 * 성공 판정은 ACK 가 아니라 도착 주기 변화. HEARTBEAT 주기는 PX4 가 거부하므로 요청하지 않는다.
 */
internal object MessageIntervalRequester {
    private val RATES_HZ = listOf(
        436 to 10f,     // CURRENT_MODE — 모드 판정 1순위
        230 to 5f,      // ESTIMATOR_STATUS — positionValid
        32 to 20f,      // LOCAL_POSITION_NED
        30 to 20f,      // ATTITUDE — RTF·가상 탐지 시각
        245 to 2f,      // EXTENDED_SYS_STATE
        33 to 5f,       // GLOBAL_POSITION_INT — 고도
        242 to 1f,      // HOME_POSITION
        24 to 1f,       // GPS_RAW_INT — 시동 준비 칩
        1 to 1f,        // SYS_STATUS — 배터리·prearm
    )

    fun requestAll(writer: UdpWriter, targetSystem: Int, targetComponent: Int) {
        for ((id, hz) in RATES_HZ) {
            writer.send(
                CommandLong(
                    targetSystem = targetSystem.toUByte(),
                    targetComponent = targetComponent.toUByte(),
                    command = MavEnumValue.of(MavCmd.SET_MESSAGE_INTERVAL),
                    param1 = id.toFloat(),
                    param2 = 1e6f / hz,          // 주기 µs
                ),
            )
        }
    }
}