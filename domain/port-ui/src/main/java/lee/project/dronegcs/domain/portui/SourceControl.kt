package lee.project.dronegcs.domain.portui

import kotlinx.coroutines.flow.StateFlow
import lee.project.dronegcs.domain.model.source.DetectionSourceId
import lee.project.dronegcs.domain.model.source.VideoSourceId

public data class SourceSelection(val video: VideoSourceId, val detection: DetectionSourceId, val replayFile: String?)

/** 입력원 교체. 비행 중 교체는 화면이 availableActions 로 막는다 — 여기서는 보지 않는다. */
public interface SourceControl {
    public val current: StateFlow<SourceSelection?>
    public val videoOptions: List<VideoSourceId>          // 고를 수 있는 입력원 (바인딩된 것만)
    public val detectionOptions: List<DetectionSourceId>
    public fun select(video: VideoSourceId, detection: DetectionSourceId, replayFile: String? = null)
}