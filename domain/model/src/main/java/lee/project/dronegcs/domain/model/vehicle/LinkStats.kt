package lee.project.dronegcs.domain.model.vehicle

/** 진단 화면용 링크 통계. */
public data class LinkStats(
    val rttMs: Float?,                  // TIMESYNC 왕복. null = 아직 응답 없음
    val currentModeAgeMs: Long?,        // 마지막 CURRENT_MODE 이후
    val sendQueueDepth: Int,            // 송신 FIFO 길이
    val sendLatencyMs: Float,           // 송신 요청 → 소켓 쓰기
) {
    public companion object {
        public val NONE: LinkStats = LinkStats(null, null, 0, 0f)
    }
}