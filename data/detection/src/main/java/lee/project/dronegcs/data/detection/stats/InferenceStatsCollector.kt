package lee.project.dronegcs.data.detection.stats

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import lee.project.dronegcs.domain.model.perception.InferenceStats

/** 사용 가속기·최근 추론 시간. 진단 화면이 본다. */
internal class InferenceStatsCollector {
    private val _stats = MutableStateFlow(InferenceStats.Companion.NONE)
    val stats: StateFlow<InferenceStats> = _stats.asStateFlow()

    fun accelerator(name: String, fellBackToCpu: Boolean) =
        _stats.update { it.copy(accelerator = name, fellBackToCpu = fellBackToCpu) }

    fun record(inferenceMs: Float, frameToResultMs: Float) =
        _stats.update { it.copy(inferenceMs = inferenceMs, frameToResultMs = frameToResultMs) }
}