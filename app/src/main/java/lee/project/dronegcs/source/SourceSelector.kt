package lee.project.dronegcs.source

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import lee.project.dronegcs.core.video.FrameSource
import lee.project.dronegcs.core.video.frame.VideoFrame
import lee.project.dronegcs.data.video.VideoInput
import lee.project.dronegcs.di.source.AppScope
import lee.project.dronegcs.domain.model.perception.DetectionBatch
import lee.project.dronegcs.domain.model.perception.InferenceStats
import lee.project.dronegcs.domain.model.perception.VideoStats
import lee.project.dronegcs.domain.model.source.DetectionSourceId
import lee.project.dronegcs.domain.model.source.VideoSourceId
import lee.project.dronegcs.domain.port.DetectionInput
import lee.project.dronegcs.domain.port.DetectionStream
import lee.project.dronegcs.domain.port.InferenceStatus
import lee.project.dronegcs.domain.port.VideoStatus
import lee.project.dronegcs.domain.portui.DetectionFeed
import lee.project.dronegcs.domain.portui.SourceControl
import lee.project.dronegcs.domain.portui.SourceSelection
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

/**
 * 선택된 입력원의 프록시. 프록시는 속성마다 따로 연다 — 한 클래스가 VideoStatus·InferenceStatus 를
 * 같이 구현하면 stats 이름이 겹친다. 생성자에서는 Provider.get() 을 부르지 않는다 (기본 입력원은 Application.onCreate).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class SourceSelector @Inject constructor(
    private val videoInputs: Map<VideoSourceId, @JvmSuppressWildcards Provider<VideoInput>>,
    private val detectionInputs: Map<DetectionSourceId, @JvmSuppressWildcards Provider<DetectionInput>>,
    @AppScope appScope: CoroutineScope,
) : SourceControl {
    private val videoInput = MutableStateFlow<VideoInput?>(null)
    private val detectionInput = MutableStateFlow<DetectionInput?>(null)
    private val _current = MutableStateFlow<SourceSelection?>(null)
    override val current: StateFlow<SourceSelection?> = _current.asStateFlow()
    override val videoOptions: List<VideoSourceId> = videoInputs.keys.sorted()
    override val detectionOptions: List<DetectionSourceId> = detectionInputs.keys.sorted()

    val frameSource: FrameSource = object : FrameSource {
        override val frames: StateFlow<VideoFrame?> = videoInput
            .flatMapLatest { it?.frames?.frames ?: flowOf(null) }
            .stateIn(appScope, SharingStarted.Eagerly, null)
    }

    val videoStatus: VideoStatus = object : VideoStatus {
        override val stats: StateFlow<VideoStats> = videoInput
            .flatMapLatest { it?.status?.stats ?: flowOf(VideoStats.NONE) }
            .stateIn(appScope, SharingStarted.Eagerly, VideoStats.NONE)
    }

    val detectionStream: DetectionStream = object : DetectionStream {
        // 공유 버퍼를 직접 DROP_OLDEST 로 — flatMapLatest 뒤 buffer() 는 shareIn 에 합쳐지지 않아
        // 느린 수집자 하나가 64건 뒤 공유 코루틴을 멈추고 오버레이까지 끊는다 (§5 와 같은 정책)
        private val shared = MutableSharedFlow<DetectionBatch>(replay = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
        override val batches: SharedFlow<DetectionBatch> = shared.asSharedFlow()

        init {
            detectionInput.flatMapLatest { it?.stream?.batches ?: emptyFlow() }.onEach { shared.tryEmit(it) }.launchIn(appScope)
        }
    }

    val inferenceStatus: InferenceStatus = object : InferenceStatus {
        override val stats: StateFlow<InferenceStats> = detectionInput
            .flatMapLatest { it?.status?.stats ?: flowOf(InferenceStats.NONE) }
            .stateIn(appScope, SharingStarted.Eagerly, InferenceStats.NONE)
    }

    val detectionFeed: DetectionFeed = object : DetectionFeed {
        override val detections: StateFlow<DetectionBatch?> =
            detectionStream.batches.stateIn<DetectionBatch?>(appScope, SharingStarted.Eagerly, null)
    }

    /** 이전 입력원을 close()(소켓·MediaCodec·LiteRT 해제) 한 뒤 새 것을 start() 한다. */
    @Synchronized
    override fun select(video: VideoSourceId, detection: DetectionSourceId, replayFile: String?) {
        // REPLAY 는 파일 인자가 필요해 맵에 없다 — 리플레이를 만들 때 이 자리에서 따로 연다
        val newVideo = requireNotNull(videoInputs[video]) { "영상 입력원 없음: $video" }.get()
        val newDetection = requireNotNull(detectionInputs[detection]) { "탐지 입력원 없음: $detection" }.get()

        // 소비자(탐지) → 생산자(영상) 순으로 닫고, 생산자 → 소비자 순으로 연다
        detectionInput.value?.close()
        videoInput.value?.close()
        videoInput.value = newVideo.also { it.start() }
        detectionInput.value = newDetection.also { it.start() }
        _current.value = SourceSelection(video, detection, replayFile)
    }
}