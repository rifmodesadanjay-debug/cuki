package app.novamouse.presentation.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.novamouse.domain.Accent

object Spacing {
    val s = 8.dp
    val m = 16.dp
    val l = 24.dp
}

@Composable
fun NovaTheme(accent: Accent, pureBlack: Boolean, content: @Composable () -> Unit) {
    val primary = Color(accent.argb)
    val secondary = Color(if (accent == Accent.VIOLET) Accent.BLUE.argb else Accent.VIOLET.argb)
    val background = if (pureBlack) Color.Black else Color(0xFF101114)
    val card = if (pureBlack) Color(0xFF111216) else Color(0xFF191A20)
    val text = Color(0xFFF5F1EA)
    val muted = Color(0xFF9C9AA6)
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = primary,
            onPrimary = Color(0xFF0C0C10),
            secondary = secondary,
            secondaryContainer = primary.copy(alpha = .2f),
            onSecondaryContainer = text,
            background = background,
            surface = background,
            surfaceContainer = card,
            surfaceContainerHigh = card,
            surfaceContainerHighest = Color(0xFF25262E),
            onBackground = text,
            onSurface = text,
            onSurfaceVariant = muted,
            outline = muted,
            outlineVariant = Color(0xFF2C2D36),
        ),
        shapes = Shapes(medium = RoundedCornerShape(22.dp)),
        content = content,
    )
}
