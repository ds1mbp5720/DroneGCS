package lee.project.dronegcs.domain.port

import kotlinx.coroutines.flow.StateFlow
import lee.project.dronegcs.domain.model.perception.InferenceStats

/** 선택된 탐지 입력원의 통계 (SourceSelector 가 프록시). */
public interface InferenceStatus {
    public val stats: StateFlow<InferenceStats>
}