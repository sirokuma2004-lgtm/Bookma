package app.bukumaseiri.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object AppColors {
    val bg = Color(0xFFF6F7F9)
    val card = Color.White
    val line = Color(0xFFE4E7EC)
    val field = Color(0xFFDDE1E8)
    val ink = Color(0xFF15171C)
    val sub = Color(0xFF5B6170)
    val accent = Color(0xFF3B5BDB)
    val accentSoft = Color(0xFFE7ECFF)
    val accentDeep = Color(0xFF2B44A8)
    val warn = Color(0xFFB54708)
    val warnSoft = Color(0xFFFFF1E6)
    val warnDeep = Color(0xFF7A2E05)
    val danger = Color(0xFFC4320A)
    val dangerLine = Color(0xFFF1C4B4)
    val scrim = Color(0xB80C0E12)
}

private val scheme = lightColorScheme(
    primary = AppColors.accent,
    onPrimary = Color.White,
    primaryContainer = AppColors.accentSoft,
    onPrimaryContainer = AppColors.accentDeep,
    secondaryContainer = AppColors.accentSoft,
    onSecondaryContainer = AppColors.accentDeep,
    background = AppColors.bg,
    onBackground = AppColors.ink,
    surface = Color.White,
    onSurface = AppColors.ink,
    onSurfaceVariant = AppColors.sub,
    surfaceVariant = Color(0xFFEEF0F3),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color(0xFFEEF0F3),
    outline = AppColors.field,
    outlineVariant = AppColors.line,
    error = AppColors.danger,
    inverseSurface = Color(0xFF23262E),
    inverseOnSurface = Color.White,
    inversePrimary = Color(0xFFA9BCFF),
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, content = content)
}
