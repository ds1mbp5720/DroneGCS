package lee.project.dronegcs.feature.diagnostics.presentation

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import lee.project.dronegcs.domain.model.ui.DiagnosticsSnapshot
import lee.project.dronegcs.domain.portui.DiagnosticsFeed
import javax.inject.Inject

@HiltViewModel
class DiagnosticsViewModel @Inject constructor(feed: DiagnosticsFeed) : ViewModel() {
    val snapshot: StateFlow<DiagnosticsSnapshot> = feed.snapshot
}