package lee.project.dronegcs.data.video

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import lee.project.dronegcs.core.video.FrameSource
import lee.project.dronegcs.core.video.source.FileVideoReader
import lee.project.dronegcs.data.video.stats.FpsWindow
import lee.project.dronegcs.domain.model.perception.VideoStats
import lee.project.dronegcs.domain.port.Clock
import lee.project.dronegcs.domain.port.Logger
import lee.project.dronegcs.domain.port.VideoStatus

internal class FileFrameSource(
    context: Context,
    uri: Uri,
    private val clock: Clock,
    logger: Logger,
) : VideoInput {
    private val fps = FpsWindow()
    @Volatile
    private var lastArrivalNs = 0L
    @Volatile
    private var lastLatencyMs = 0f

    private val reader = FileVideoReader(
        context, uri, clock::nowNs,
        onDecoded = { frame, latencyMs ->
            fps.add(frame.arrivalNs)
            lastArrivalNs = frame.arrivalNs
            lastLatencyMs = latencyMs
        },
        onError = { logger.w(TAG, "영상 파일 재생 실패: $uri", it) },
    )
    private val _stats = MutableStateFlow(VideoStats.NONE)
    private var scope: CoroutineScope? = null

    override val frames: FrameSource = reader
    override val status: VideoStatus = object : VideoStatus {
        override val stats: StateFlow<VideoStats> = _stats.asStateFlow()
    }

    override fun start() {
        reader.start()
        // 정지하면 fps 가 0 으로 내려가야 하므로 프레임 콜백이 아니라 주기로 갱신한다
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default).also {
            it.launch {
                while (isActive) {
                    _stats.value = VideoStats(
                        fps.fps(clock.nowNs()),
                        lastArrivalNs,
                        packetLossPct = null,
                        lastLatencyMs
                    )
                    delay(STATS_PERIOD_MS)
                }
            }
        }
    }

    override fun close() {
        scope?.cancel()
        reader.close()
    }

    private companion object {
        const val TAG = "FileFrameSource"
        const val STATS_PERIOD_MS = 250L
    }
}