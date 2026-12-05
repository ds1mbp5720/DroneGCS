package lee.project.dronegcs.data.detection

import android.content.Context
import lee.project.dronegcs.core.video.FrameSource
import lee.project.dronegcs.domain.port.Clock
import lee.project.dronegcs.domain.port.DetectionInput
import lee.project.dronegcs.domain.port.Logger

/** 공개 조립점. 입력원은 부를 때 만든다. */
class DetectionSources(
    private val context: Context,
    private val clock: Clock,
    private val logger: Logger,
) {
    /** frames 는 start() 때 부른다 — 선택된 FrameSource(프록시)를 함수로 받아 순환을 끊는다. */
    fun createLiteRt(frames: () -> FrameSource): DetectionInput =
        LiteRtDetectionStream(context, clock, logger, frames, MIN_SCORE)

    private companion object {
        const val MIN_SCORE = 0.5f          // MissionConfig.minScore 가 생기면 그 값으로 (§5 단일 출처)
    }
}