package lee.project.dronegcs.data.vehicle.offboard

import lee.project.dronegcs.data.vehicle.stick.StickStream
import lee.project.dronegcs.domain.model.command.WatchdogExpired
import lee.project.dronegcs.domain.model.control.VelocityBody

/**
 * Offboard 속도의 송신 워치독 (§5·§6). 마지막 값의 나이로 단계를 정한다:
 * ≤ 250ms 값 / 넘으면 0 / 1s 넘으면 WatchdogExpired(epoch) 1회 / 1.5s 넘으면 송신 중지.
 * 틱(공용 ticker)이 단계를 진행하므로 actor 가 멈춰도 돈다. 중지한 epoch 이하의 setVelocity 는 받지 않는다.
 * actor(set)·ticker(onTick) 스레드가 같이 부른다.
 */
internal class SetpointWatchdog {
    data class Tick(val send: VelocityBody?, val expired: WatchdogExpired?)

    private var sp: VelocityBody? = null
    private var epoch = 0L
    private var expiredSent = false
    private var stoppedEpoch: Long? = null

    /** false = 거부 (1.5s 로 멈춘 epoch — Offboard 재개는 새 Entering(새 epoch)에서만). null 은 늘 받는다. */
    @Synchronized
    fun set(sp: VelocityBody?, epoch: Long): Boolean {
        val stopped = stoppedEpoch
        if (sp != null && stopped != null && epoch <= stopped) return false
        this.sp = sp
        this.epoch = epoch
        expiredSent = false
        return true
    }

    /** send = 보낼 값 (null = 보내지 않음). 틱이 건너뛰어도 1s 단계는 1.5s 단계와 함께 낸다. */
    @Synchronized
    fun onTick(nowNs: Long): Tick {
        val cur = sp ?: return IDLE
        val age = nowNs - cur.createdNs
        val expired = if (age > EXPIRE_NS && !expiredSent) {
            expiredSent = true
            WatchdogExpired(epoch)
        } else {
            null
        }
        val send = when {
            age > STOP_NS -> {
                sp = null
                stoppedEpoch = epoch
                null
            }

            age > StickStream.TTL_NS -> cur.copy(forward = 0f, right = 0f, down = 0f, yawRate = 0f)
            else -> cur
        }
        return Tick(send, expired)
    }

    companion object {
        const val EXPIRE_NS = 1_000_000_000L
        const val STOP_NS = 1_500_000_000L
        private val IDLE = Tick(null, null)
    }
}