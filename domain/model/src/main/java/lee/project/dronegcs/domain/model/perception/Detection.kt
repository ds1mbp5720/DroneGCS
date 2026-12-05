package lee.project.dronegcs.domain.model.perception

public data class Detection(
    val trackId: Int,                // 단순 추적기(IoU)가 부여. UI 표적 선택·"표적 #n"에 사용
    val label: String,
    val score: Float,
    val box: Box01,
    val frameArrivalNs: Long,        // 원본 프레임의 디코딩 완료 시각 (port Clock 기준)
    val inferenceMs: Float,
)

public data class DetectionBatch(val frameArrivalNs: Long, val items: List<Detection>)