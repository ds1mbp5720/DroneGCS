package lee.project.dronegcs.feature.flight.presentation

/**
 * 지금은 영상 대기 여부만. 권한·텔레메트리·명령 칸은 MissionControl 을 붙일 때 넣는다 (§13.8).
 * bbox 와 영상 프레임은 UiState 에 넣지 않는다 — 별도 flow 로 프레임 주기에 맞춰 그린다.
 */
data class FlightUiState(val waitingForVideo: Boolean = true)