package lee.project.dronegcs.data.detection

import android.content.Context
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import lee.project.dronegcs.core.ai.inference.LiteRtRunner
import lee.project.dronegcs.core.ai.model.ModelLoader
import lee.project.dronegcs.core.ai.model.ModelSpec
import lee.project.dronegcs.core.ai.postprocess.BoxMapper
import lee.project.dronegcs.core.ai.postprocess.ScoreClassFilter
import lee.project.dronegcs.core.video.FrameSource
import lee.project.dronegcs.core.video.frame.VideoFrame
import lee.project.dronegcs.data.detection.convert.FrameToBitmap
import lee.project.dronegcs.data.detection.stats.InferenceStatsCollector
import lee.project.dronegcs.data.detection.tracker.IouTracker
import lee.project.dronegcs.domain.model.perception.Box01
import lee.project.dronegcs.domain.model.perception.Detection
import lee.project.dronegcs.domain.model.perception.DetectionBatch
import lee.project.dronegcs.domain.model.perception.InferenceStats
import lee.project.dronegcs.domain.port.Clock
import lee.project.dronegcs.domain.port.DetectionInput
import lee.project.dronegcs.domain.port.DetectionStream
import lee.project.dronegcs.domain.port.InferenceStatus
import lee.project.dronegcs.domain.port.Logger
import java.util.concurrent.Executors

/**
 * 전용 단일 스레드에서 추론한다. StateFlow 수집이 곧 conflate 라서,
 * 추론 중 도착한 프레임은 건너뛰고 끝나면 최신 1장만 받는다 (§8).
 */
internal class LiteRtDetectionStream(
    private val context: Context,
    private val clock: Clock,
    private val logger: Logger,
    private val frames: () -> FrameSource,
    private val minScore: Float,
) : DetectionInput {
    private val _batches =
        MutableSharedFlow<DetectionBatch>(replay = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    private val collector = InferenceStatsCollector()
    private var scope: CoroutineScope? = null

    override val stream: DetectionStream = object : DetectionStream {
        override val batches: SharedFlow<DetectionBatch> = _batches.asSharedFlow()
    }
    override val status: InferenceStatus = object : InferenceStatus {
        override val stats: StateFlow<InferenceStats> = collector.stats
    }

    override fun start() {
        check(scope == null) { "이미 시작됨" }
        val dispatcher =
            Executors.newSingleThreadExecutor { Thread(it, "litert") }.asCoroutineDispatcher()
        val onError = CoroutineExceptionHandler { _, e -> logger.w(TAG, "탐지 중단", e) }
        val s = CoroutineScope(SupervisorJob() + dispatcher + onError).also { scope = it }
        s.launch {
            val runner = LiteRtRunner(ModelLoader.load(context))
            try {
                if (runner.fellBackToCpu) logger.w(TAG, "GPU 가속 실패 → CPU", runner.gpuError)
                collector.accelerator(runner.accelerator, runner.fellBackToCpu)
                val toBitmap = FrameToBitmap()
                val tracker = IouTracker()
                frames().frames.filterNotNull().collect { detect(runner, toBitmap, tracker, it) }
            } finally {
                runner.close()                    // 취소돼도 추론 스레드에서 닫는다 (실행 중 추론과 겹치지 않게)
            }
        }.invokeOnCompletion { dispatcher.close() }
    }

    override fun close() {
        scope?.cancel()
    }

    private fun detect(
        runner: LiteRtRunner,
        toBitmap: FrameToBitmap,
        tracker: IouTracker,
        frame: VideoFrame
    ) {
        val g = toBitmap.convert(frame) ?: return          // 이미 재사용된 프레임 → 건너뜀
        val t0 = clock.nowNs()
        val out = runner.run(toBitmap.rgb)
        val inferenceMs = (clock.nowNs() - t0) / 1e6f
        val items = ScoreClassFilter.select(out, minScore).map { i ->
            val b = BoxMapper.toSource(
                out.boxes[4 * i],
                out.boxes[4 * i + 1],
                out.boxes[4 * i + 2],
                out.boxes[4 * i + 3],
                g
            )
            Detection(
                trackId = 0,                                 // IouTracker 가 채운다
                label = ModelSpec.CLASSES.getValue(out.classes[i].toInt()),
                score = out.scores[i],
                box = Box01(b.cx, b.cy, b.w, b.h),
                frameArrivalNs = frame.arrivalNs,
                inferenceMs = inferenceMs,
            )
        }
        _batches.tryEmit(DetectionBatch(frame.arrivalNs, tracker.assign(items)))
        collector.record(inferenceMs, frameToResultMs = (clock.nowNs() - frame.arrivalNs) / 1e6f)
    }

    private companion object {
        const val TAG = "LiteRtDetection"
    }
}