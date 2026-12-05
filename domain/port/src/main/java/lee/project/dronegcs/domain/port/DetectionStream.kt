package lee.project.dronegcs.domain.port

import kotlinx.coroutines.flow.SharedFlow
import lee.project.dronegcs.domain.model.perception.DetectionBatch

/** 실제 ML · 가상 탐지 · 리플레이. */
public interface DetectionStream {
    // hot, replay 1 — 오버레이·MissionEngine·기록기가 추론 1벌을 공유.
    // MutableSharedFlow(replay = 1, onBufferOverflow = DROP_OLDEST): 느린 수집자가 추론을 막지 않게 한다
    public val batches: SharedFlow<DetectionBatch>
}