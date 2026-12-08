package lee.project.dronegcs.domain.model.control

// §5 — 스틱 값. TTL(250ms)은 송신 계층이 createdNs 로 감시한다
public data class StickInput(
    val roll: Float, val pitch: Float, val yaw: Float,
    val throttle: Float,        // -1..1, 가운데 복귀형. 0 = MANUAL_CONTROL z 500
    val createdNs: Long,
) {
    public companion object {
        /**
         * §13.8 Stick → StickInput (화면 y 는 아래가 + 라 부호를 뒤집는다). 뗀 패드·무장 해제된 touchSeq 는 0 (§9).
         * actor(setStick)와 UI(rawStick)가 같이 쓴다.
         */
        public fun of(
            left: PadInput?,
            right: PadInput?,
            disarmed: Set<Long>,
            createdNs: Long
        ): StickInput {
            val l = left?.takeIf { it.touchSeq !in disarmed }
            val r = right?.takeIf { it.touchSeq !in disarmed }
            return StickInput(
                roll = r?.x ?: 0f,
                pitch = r?.let { -it.y } ?: 0f,
                yaw = l?.x ?: 0f,
                throttle = l?.let { -it.y } ?: 0f,
                createdNs = createdNs,
            )
        }
    }
}

public data class PadInput(
    val x: Float, val y: Float,     // -1..1, 터치 기준점 상대 입력
    val touchSeq: Long,             // 닿을 때마다 새 번호 — 무장 판정의 식별자 (§9)
)

/** 스틱 패드 자리 (§13.8 currentTouches·disarmedPads). */
public enum class Side { LEFT, RIGHT }