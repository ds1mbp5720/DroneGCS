package lee.project.dronegcs.domain.portui

import kotlinx.coroutines.flow.MutableStateFlow
import lee.project.dronegcs.domain.model.perception.DetectionBatch

public class FakeDetectionFeed : DetectionFeed {
    override val detections: MutableStateFlow<DetectionBatch?> = MutableStateFlow(null)
}