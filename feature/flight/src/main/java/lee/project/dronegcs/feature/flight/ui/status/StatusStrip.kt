package lee.project.dronegcs.feature.flight.ui.status

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import lee.project.dronegcs.core.ui.status.ChipTone
import lee.project.dronegcs.core.ui.status.StatusChip
import lee.project.dronegcs.domain.model.vehicle.LinkState
import lee.project.dronegcs.feature.flight.presentation.FlightUiState

/** 권한 칩 자리 · 모드 · 시동 · 고도 · 배터리 · 링크 나이 · RTF. 값이 없으면 "–". */
@Composable
fun StatusStrip(state: FlightUiState, modifier: Modifier = Modifier) {
    Row(modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        when (state.link) {     // 권한 칩 자리 — 지금은 연결 여부만 (MissionControl 을 붙이면 권한 상태로 바뀐다)
            LinkState.DISCONNECTED, LinkState.CONNECTING -> StatusChip("연결 안 됨")
            LinkState.LOST -> StatusChip("링크 끊김", ChipTone.Danger)
            LinkState.CONNECTED -> StatusChip("대기", ChipTone.Ok)
        }
        if (state.link == LinkState.DISCONNECTED) return@Row
        val intended = state.intendedMode?.takeIf { it != state.mode }
        StatusChip(state.mode.name + (intended?.let { " (의도 ${it.name})" } ?: ""), if (intended != null) ChipTone.Warn else ChipTone.Normal)
        StatusChip(if (state.armed) "시동" else "미시동", if (state.armed) ChipTone.Warn else ChipTone.Normal)
        StatusChip("고도 " + (state.altitudeM?.let { "%.1f m".format(it) } ?: "–"))
        StatusChip("배터리 " + (state.batteryPct?.let { "$it%" } ?: "–"), if ((state.batteryPct ?: 100) < 25) ChipTone.Warn else ChipTone.Normal)
        StatusChip("링크 " + (state.linkAgeMs?.let { "$it ms" } ?: "–"), if ((state.linkAgeMs ?: 0) > 1_500) ChipTone.Warn else ChipTone.Normal)
        StatusChip("RTF " + (state.rtf?.let { "%.2f".format(it) } ?: "–"), if ((state.rtf ?: 1f) < 0.6f) ChipTone.Warn else ChipTone.Normal)
    }
}