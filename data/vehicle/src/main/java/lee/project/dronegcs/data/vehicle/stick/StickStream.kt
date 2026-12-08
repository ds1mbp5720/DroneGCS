package lee.project.dronegcs.data.vehicle.stick

import com.divpundir.mavlink.definitions.common.ManualControl
import lee.project.dronegcs.domain.model.control.StickInput
import kotlin.math.roundToInt

/**
 * 마지막 스틱 값 + TTL (§5·§6). 매 틱 valueAt → MANUAL_CONTROL.
 * TTL 은 값 변화가 아니라 입력원 생존을 본다 — 누르고 있는 동안 UI 가 20Hz 로 시각을 다시 찍는다.
 */
internal class StickStream {
    @Volatile
    private var latest: StickInput? = null

    fun set(input: StickInput?) {
        latest = input
    }

    /** null = 중립 (값 없음 또는 TTL 넘음). */
    fun valueAt(nowNs: Long): StickInput? = latest?.takeIf { nowNs - it.createdNs <= TTL_NS }

    companion object {
        /** 모든 setpoint 공통 유효기한 (§5). 이보다 오래되면(>) 중립/0. */
        const val TTL_NS = 250_000_000L

        /** §6: x = pitch·y = roll·r = yaw (−1000..1000), z = throttle (0..1000, 가운데 500). null = 중립. */
        fun manualControl(input: StickInput?, targetSystem: Int): ManualControl = ManualControl(
            target = targetSystem.toUByte(),
            x = (1000 * unit(input?.pitch)).roundToInt().toShort(),
            y = (1000 * unit(input?.roll)).roundToInt().toShort(),
            z = (500 + 500 * unit(input?.throttle)).roundToInt().toShort(),
            r = (1000 * unit(input?.yaw)).roundToInt().toShort(),
        )   // (확인) 필드 이름 target·x·y·z·r 과 Short 타입

        /** −1..1 로 자른다. NaN 은 0 (roundToInt 가 NaN 에서 던져 ticker 가 죽지 않게). */
        private fun unit(v: Float?): Float = if (v == null || v.isNaN()) 0f else v.coerceIn(-1f, 1f)
    }
}