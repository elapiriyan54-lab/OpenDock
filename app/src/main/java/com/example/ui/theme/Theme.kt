package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val SurfaceHighest = Color(0xFF2A334A)

private val StudyHubDarkColorScheme = darkColorScheme(
    primary = ElectricIndigo,
    onPrimary = OnAccent,
    primaryContainer = IndigoContainer,
    onPrimaryContainer = Color(0xFFCAD3FF),
    secondary = WarmGold,
    onSecondary = OnGold,
    secondaryContainer = WarmGoldSurface,
    onSecondaryContainer = WarmGold,
    tertiary = CyanAccent,
    onTertiary = Color(0xFF061B29),
    background = ObsidianCanvas,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianInput,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = SurfaceHighest,
    outline = SlateBorder,
    outlineVariant = SlateBorderSubtle,
    error = CoralError,
    onError = OnCoral,
    errorContainer = CoralErrorContainer,
    onErrorContainer = CoralError
)

private val StudyHubShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun StudyHubTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = false
            insetsController.isAppearanceLightNavigationBars = false
        }
    }

    MaterialTheme(
        colorScheme = StudyHubDarkColorScheme,
        typography = StudyHubTypography,
        shapes = StudyHubShapes,
        content = content
    )
}
