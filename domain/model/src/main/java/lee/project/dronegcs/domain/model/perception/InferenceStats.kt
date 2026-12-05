package lee.project.dronegcs.domain.model.perception

public data class InferenceStats(
    val accelerator: String,
    val fellBackToCpu: Boolean,
    val inferenceMs: Float,
    val frameToResultMs: Float,      // 프레임 도착 → 탐지 결과
) {
    public companion object {
        public val NONE: InferenceStats = InferenceStats("-", false, 0f, 0f)
    }
}