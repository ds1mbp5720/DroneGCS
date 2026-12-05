package lee.project.dronegcs.source

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import lee.project.dronegcs.core.video.FrameSource
import lee.project.dronegcs.core.video.frame.VideoFrame
import lee.project.dronegcs.data.video.VideoInput
import lee.project.dronegcs.domain.model.perception.DetectionBatch
import lee.project.dronegcs.domain.model.perception.InferenceStats
import lee.project.dronegcs.domain.model.perception.VideoStats
import lee.project.dronegcs.domain.model.source.DetectionSourceId.LITERT
import lee.project.dronegcs.domain.model.source.VideoSourceId.FILE
import lee.project.dronegcs.domain.port.DetectionInput
import lee.project.dronegcs.domain.port.DetectionStream
import lee.project.dronegcs.domain.port.InferenceStatus
import lee.project.dronegcs.domain.port.VideoStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.inject.Provider

@OptIn(ExperimentalCoroutinesApi::class)
class SourceSelectorTest {

    private class FakeVideo : VideoInput {
        var closed = false
        override val frames = object : FrameSource { override val frames = MutableStateFlow<VideoFrame?>(null) }
        override val status = object : VideoStatus { override val stats = MutableStateFlow(VideoStats.NONE) }
        override fun start() {}
        override fun close() { closed = true }
    }

    private class FakeDetection : DetectionInput {
        var closed = false
        val batches = MutableSharedFlow<DetectionBatch>(replay = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
        override val stream = object : DetectionStream { override val batches = this@FakeDetection.batches }
        override val status = object : InferenceStatus { override val stats = MutableStateFlow(InferenceStats.NONE) }
        override fun start() {}
        override fun close() { closed = true }
    }

    @Test
    fun 교체하면_이전_입력원을_닫는다() = runTest {
        val videos = mutableListOf<FakeVideo>()
        val detections = mutableListOf<FakeDetection>()
        val selector = SourceSelector(
            mapOf(FILE to Provider { FakeVideo().also(videos::add) }),
            mapOf(LITERT to Provider { FakeDetection().also(detections::add) }),
            backgroundScope,
        )
        selector.select(FILE, LITERT)
        selector.select(FILE, LITERT)

        assertTrue(videos[0].closed && detections[0].closed)
        assertFalse(videos[1].closed || detections[1].closed)
    }

    @Test
    fun 느린_수집자가_있어도_다른_수집자는_계속_받는다() = runTest {
        val detection = FakeDetection()
        val selector = SourceSelector(mapOf(FILE to Provider { FakeVideo() }), mapOf(LITERT to Provider { detection }), backgroundScope)
        selector.select(FILE, LITERT)

        val never = CompletableDeferred<Unit>()
        backgroundScope.launch { selector.detectionStream.batches.collect { never.await() } }   // 첫 값에서 멈춘다
        val received = mutableListOf<Long>()
        backgroundScope.launch { selector.detectionStream.batches.collect { received += it.frameArrivalNs } }
        runCurrent()

        for (t in 1L..100L) {                      // 공유 버퍼(64)를 넘겨야 멈춤이 드러난다
            detection.batches.emit(DetectionBatch(t, emptyList()))
            runCurrent()
        }
        assertEquals(100L, received.last())
    }
}