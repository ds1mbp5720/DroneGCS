package lee.project.dronegcs.domain.model.source

// @MapKey 로 쓰려고 enum. 리플레이 파일 같은 인자는 SourceControl.select 의 인자로
public enum class VideoSourceId { RTP, FILE, CAMERA }

public enum class DetectionSourceId { LITERT, VIRTUAL, REPLAY }