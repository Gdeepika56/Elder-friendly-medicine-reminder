package com.example.medicinereminder.view.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = TealPrimaryLight,
    onPrimary = TealPrimaryDark,
    secondary = WarningAmber,
    onSecondary = Color.White,
    error = DangerRed,
    onError = Color.White,
    background = Color(0xFF121212),
    onBackground = Color(0xFFECECEC),
    surface = Color(0xFF1E1E1E),
    onSurface = Color(0xFFECECEC)
)

private val LightColorScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = Color.White,
    primaryContainer = TealPrimaryLight,
    onPrimaryContainer = TealPrimaryDark,
    secondary = WarningAmber,
    onSecondary = Color.White,
    error = DangerRed,
    onError = Color.White,
    background = SurfaceBackground,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceBackground,
    onSurfaceVariant = TextSecondary,
    outline = DividerColor
)

@Composable
fun MedicineReminderTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Deliberately not using Material You dynamic color: it derives colors from the
    // device wallpaper, which cannot guarantee WCAG-AA contrast and made this app look
    // different (and sometimes lower-contrast) on every device — the wrong trade-off for
    // an accessibility-focused, elderly-user study where a consistent, tested palette matters
    // more than personalization.
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
