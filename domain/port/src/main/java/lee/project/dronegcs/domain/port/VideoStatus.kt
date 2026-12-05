package lee.project.dronegcs.domain.port

import kotlinx.coroutines.flow.StateFlow
import lee.project.dronegcs.domain.model.perception.VideoStats

public interface VideoStatus {
    public val stats: StateFlow<VideoStats>
}