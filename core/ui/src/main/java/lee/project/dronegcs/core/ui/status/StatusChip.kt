package lee.project.dronegcs.core.ui.status

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import lee.project.dronegcs.core.ui.theme.Tokens

enum class ChipTone { Normal, Ok, Warn, Danger }

@Composable
fun StatusChip(text: String, tone: ChipTone = ChipTone.Normal, modifier: Modifier = Modifier) {
    val bg = when (tone) {
        ChipTone.Normal -> Tokens.ChipBackground
        ChipTone.Ok -> Tokens.Ok
        ChipTone.Warn -> Tokens.Warn
        ChipTone.Danger -> Tokens.Danger
    }
    Text(
        text,
        modifier.background(bg, RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 4.dp),
        color = Color.White,
        fontSize = Tokens.ChipLabel,
    )
}