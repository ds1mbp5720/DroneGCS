package lee.project.dronegcs.feature.diagnostics.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import lee.project.dronegcs.domain.model.ui.DiagnosticsSnapshot

@Composable
fun DiagnosticsScreen(snapshot: DiagnosticsSnapshot, onBack: () -> Unit) {
    val v = snapshot.video
    val i = snapshot.inference
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.padding(16.dp)) {
            TextButton(onClick = onBack) { Text("← 비행 화면") }
            Text("영상", style = MaterialTheme.typography.titleMedium)
            StatRow("fps", "%.1f".format(v.fps))
            StatRow("디코딩 지연", "%.1f ms".format(v.decodeLatencyMs))
            Text("추론", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp))
            StatRow("가속기", i.accelerator + if (i.fellBackToCpu) " (GPU 실패 → CPU)" else "")
            StatRow("추론 시간", "%.1f ms".format(i.inferenceMs))
            StatRow("프레임 → 결과", "%.1f ms".format(i.frameToResultMs))
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(Modifier.padding(vertical = 2.dp)) {
        Text(label, Modifier.width(120.dp))
        Text(value)
    }
}