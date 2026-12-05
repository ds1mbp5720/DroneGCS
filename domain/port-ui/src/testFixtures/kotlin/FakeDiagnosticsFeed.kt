package lee.project.dronegcs.domain.portui

import kotlinx.coroutines.flow.MutableStateFlow
import lee.project.dronegcs.domain.model.ui.DiagnosticsSnapshot

public class FakeDiagnosticsFeed : DiagnosticsFeed {
    override val snapshot: MutableStateFlow<DiagnosticsSnapshot> = MutableStateFlow(DiagnosticsSnapshot.NONE)
}