package lee.project.dronegcs.domain.model.control

// §5 — Offboard 속도 setpoint (기체 기준). MissionEngine 20Hz 틱이 매번 새 시각으로 보낸다
public data class VelocityBody(
    val forward: Float, val right: Float, val down: Float, val yawRate: Float,
    val createdNs: Long,
)