package lee.project.dronegcs.di.source

import android.content.Context
import android.net.Uri
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import lee.project.dronegcs.core.video.FrameSource
import lee.project.dronegcs.data.detection.DetectionSources
import lee.project.dronegcs.data.video.VideoInput
import lee.project.dronegcs.data.video.VideoSources
import lee.project.dronegcs.domain.model.source.DetectionSourceId
import lee.project.dronegcs.domain.model.source.VideoSourceId
import lee.project.dronegcs.domain.port.Clock
import lee.project.dronegcs.domain.port.DetectionInput
import lee.project.dronegcs.domain.port.Logger
import lee.project.dronegcs.domain.portui.DetectionFeed
import lee.project.dronegcs.domain.portui.DiagnosticsFeed
import lee.project.dronegcs.domain.portui.SourceControl
import lee.project.dronegcs.source.SourceSelector
import lee.project.dronegcs.source.TempDiagnosticsFeed
import java.io.File
import javax.inject.Provider
import javax.inject.Qualifier
import javax.inject.Singleton

/** 앱 범위 코루틴 — 프로세스와 수명이 같다. */
@Qualifier
annotation class AppScope

@Module
@InstallIn(SingletonComponent::class)
object SourceModule {
    @Provides @Singleton @AppScope
    fun appScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Provides @Singleton
    fun videoSources(@ApplicationContext context: Context, clock: Clock, logger: Logger) = VideoSources(context, clock, logger)

    @Provides @Singleton
    fun detectionSources(@ApplicationContext context: Context, clock: Clock, logger: Logger) = DetectionSources(context, clock, logger)

    // 맵 값은 Provider 로 받는다 — 고를 때 새로 만들고, 안 쓰는 입력원은 만들지 않는다
    /** 테스트 영상: adb push test.mp4 /sdcard/Android/data/lee.project.dronegcs/files/ */
    @Provides @IntoMap @VideoSourceKey(VideoSourceId.FILE)
    fun fileVideo(sources: VideoSources, @ApplicationContext context: Context): VideoInput =
        sources.createFile(Uri.fromFile(File(context.getExternalFilesDir(null), "test.mp4")))

    /** LiteRT → FrameSource(프록시) → 맵 → LiteRT 순환은 Provider 로 끊는다. */
    @Provides @IntoMap @DetectionSourceKey(DetectionSourceId.LITERT)
    fun liteRt(sources: DetectionSources, selector: Provider<SourceSelector>): DetectionInput =
        sources.createLiteRt { selector.get().frameSource }

    @Provides fun sourceControl(selector: SourceSelector): SourceControl = selector
    @Provides fun frameSource(selector: SourceSelector): FrameSource = selector.frameSource
    @Provides fun detectionFeed(selector: SourceSelector): DetectionFeed = selector.detectionFeed
    @Provides fun diagnosticsFeed(feed: TempDiagnosticsFeed): DiagnosticsFeed = feed
}