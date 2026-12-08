package app.anchor.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object Palette {
    val bg = Color(0xFF080B0A)
    val card = Color(0xFF111715)
    val cardHigh = Color(0xFF18201D)
    val line = Color(0xFF232C28)
    val mint = Color(0xFF5EE29A)
    val mintDim = Color(0xFF1C3A2A)
    val amber = Color(0xFFE8A23A)
    val red = Color(0xFFE2635E)
    val text = Color(0xFFEFF4F1)
    val muted = Color(0xFF8E9A94)
}

@Composable
fun AnchorTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Palette.mint,
            onPrimary = Color(0xFF04140B),
            background = Palette.bg,
            surface = Palette.card,
            surfaceVariant = Palette.cardHigh,
            onSurface = Palette.text,
            onSurfaceVariant = Palette.muted,
            outline = Palette.line,
            error = Palette.red,
        ),
        content = content,
    )
}
