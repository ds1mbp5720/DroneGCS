package lee.project.dronegcs.source

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import lee.project.dronegcs.di.source.AppScope
import lee.project.dronegcs.domain.model.ui.DiagnosticsSnapshot
import lee.project.dronegcs.domain.portui.DiagnosticsFeed
import javax.inject.Inject
import javax.inject.Singleton

/** 영상·추론 통계만 묶는 임시 진단 피드. DiagnosticsAggregator(A2-08)로 바꾸면 지운다. */
@Singleton
class TempDiagnosticsFeed @Inject constructor(
    selector: SourceSelector,
    @AppScope scope: CoroutineScope,
) : DiagnosticsFeed {
    override val snapshot: StateFlow<DiagnosticsSnapshot> =
        combine(selector.videoStatus.stats, selector.inferenceStatus.stats, ::DiagnosticsSnapshot)
            .stateIn(scope, SharingStarted.Eagerly, DiagnosticsSnapshot.NONE)
}