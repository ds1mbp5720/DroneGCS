package lee.project.dronegcs.domain.portui

import kotlinx.coroutines.flow.StateFlow
import lee.project.dronegcs.domain.model.ui.DiagnosticsSnapshot

/** exportLog()·clearLog() 는 LogStore 를 만들 때 넣는다 (§4.3). */
public interface DiagnosticsFeed {
    public val snapshot: StateFlow<DiagnosticsSnapshot>
}