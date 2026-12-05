package lee.project.dronegcs.domain.model.ui

import lee.project.dronegcs.domain.model.perception.InferenceStats
import lee.project.dronegcs.domain.model.perception.VideoStats

/** 진단 화면 한 장. 지금은 영상·추론 칸만 — 링크·단계별 지연은 DiagnosticsAggregator 를 만들 때 넣는다. */
public data class DiagnosticsSnapshot(val video: VideoStats, val inference: InferenceStats) {
    public companion object {
        public val NONE: DiagnosticsSnapshot =
            DiagnosticsSnapshot(VideoStats.NONE, InferenceStats.NONE)
    }
}