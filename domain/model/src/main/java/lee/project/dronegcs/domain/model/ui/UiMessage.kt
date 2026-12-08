package lee.project.dronegcs.domain.model.ui

/** 메시지 영역 한 줄 — 내용·심각도·만료 시각 (§13.2). 앱 범위 세션의 상태라 화면 이동에도 남는다. */
public data class UiMessage(val text: String, val severity: Severity, val expiresAtNs: Long) {
    /** HIGH 는 최근 2개까지 쌓는다 (§13.2). */
    public enum class Severity { NORMAL, HIGH }
}