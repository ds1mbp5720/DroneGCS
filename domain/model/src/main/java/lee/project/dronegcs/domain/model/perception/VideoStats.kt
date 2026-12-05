package lee.project.dronegcs.domain.model.perception

public data class VideoStats(
    val fps: Float,                  // 최근 1s 창의 측정값 (정지 중에는 0)
    val lastFrameArrivalNs: Long,
    val packetLossPct: Float?,       // 손실률은 RTP 입력원만 (그 밖은 null)
    val decodeLatencyMs: Float,      // 수신 → 디코딩 완료
) {
    public companion object {
        public val NONE: VideoStats = VideoStats(0f, 0L, null, 0f)
    }
}