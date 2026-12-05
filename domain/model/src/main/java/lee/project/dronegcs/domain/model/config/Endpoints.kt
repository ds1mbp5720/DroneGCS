package lee.project.dronegcs.domain.model.config

/** ConnectionControl·VehicleGateway.connect — 앱이 여는 로컬 포트. */
public data class MavlinkEndpoint(val localPort: Int = 14550)

/** RTP 입력원이 받는 포트 (ConfigStore 에 저장). */
public data class VideoEndpoint(val port: Int = 5600)