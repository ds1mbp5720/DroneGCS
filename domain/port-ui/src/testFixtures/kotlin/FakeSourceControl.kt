package lee.project.dronegcs.domain.portui

import kotlinx.coroutines.flow.MutableStateFlow
import lee.project.dronegcs.domain.model.source.DetectionSourceId
import lee.project.dronegcs.domain.model.source.VideoSourceId

public class FakeSourceControl : SourceControl {
    override val current: MutableStateFlow<SourceSelection?> = MutableStateFlow(null)
    public val selected: MutableList<SourceSelection> = mutableListOf()

    override fun select(video: VideoSourceId, detection: DetectionSourceId, replayFile: String?) {
        val s = SourceSelection(video, detection, replayFile)
        selected += s
        current.value = s
    }
}