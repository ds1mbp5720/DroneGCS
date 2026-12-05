package lee.project.dronegcs.domain.portui

import kotlinx.coroutines.flow.StateFlow
import lee.project.dronegcs.domain.model.perception.DetectionBatch

/** bbox 오버레이용 읽기 전용. */
public interface DetectionFeed {
    public val detections: StateFlow<DetectionBatch?>
}