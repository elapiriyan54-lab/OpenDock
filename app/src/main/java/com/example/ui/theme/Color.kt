package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Deep Obsidian & Midnight Charcoal Palette (matching reference screenshots)
val ObsidianCanvas = Color(0xFF0B0D12)
val ObsidianSurface = Color(0xFF131722)
val ObsidianSurfaceElevated = Color(0xFF191F2E)
val ObsidianSurfaceHigh = Color(0xFF21283B)
val ObsidianInput = Color(0xFF0E121C)

// Borders
val SlateBorder = Color(0xFF252D40)
val SlateBorderSubtle = Color(0xFF1E2536)
val DashedBorderColor = Color(0xFF3A445E)

// Signature Vibrant Blue -> Violet Gradient Accent
val IndigoGlowStart = Color(0xFF3B63F6)
val IndigoGlowEnd = Color(0xFF6044F5)
val ElectricIndigo = Color(0xFF5B6EF5)
val IndigoContainer = Color(0xFF1D2245)

// Signature Warm Gold / Amber Highlight Accent
val WarmGold = Color(0xFFF0C674)
val WarmGoldBorder = Color(0xFF8C7041)
val WarmGoldSurface = Color(0xFF231F1A)

// Secondary Cool Accents
val CyanAccent = Color(0xFF38BDF8)
val CyanSurface = Color(0xFF162738)
val EmeraldAccent = Color(0xFF34D399)
val CoralError = Color(0xFFFB7185)
val CoralErrorContainer = Color(0xFF421724)

// Text Colors
val TextPrimary = Color(0xFFF3F5FA)
val TextSecondary = Color(0xFF94A0B8)
val TextMuted = Color(0xFF808CA6)
val OnAccent = Color(0xFFFFFFFF)
val OnGold = Color(0xFF261C0A)
val OnCoral = Color(0xFF360814)

// Cool tinted icon-box styles (surface fill, border, foreground tint)
data class PortalBadgeStyle(
    val fill: Color,
    val border: Color,
    val content: Color
)

val GoldPortalBadge = PortalBadgeStyle(
    fill = WarmGoldSurface,
    border = WarmGoldBorder.copy(alpha = 0.7f),
    content = WarmGold
)

val CoolPortalBadges = listOf(
    PortalBadgeStyle(Color(0xFF162536), Color(0xFF26425E), Color(0xFF38BDF8)),
    PortalBadgeStyle(Color(0xFF19203A), Color(0xFF2E3B6B), Color(0xFF60A5FA)),
    PortalBadgeStyle(Color(0xFF1F213B), Color(0xFF3B3F70), Color(0xFF818CF8)),
    PortalBadgeStyle(Color(0xFF15292E), Color(0xFF234952), Color(0xFF2DD4BF)),
    PortalBadgeStyle(Color(0xFF221D36), Color(0xFF3D3263), Color(0xFFA78BFA))
)

// Backwards-compatible aliases used in existing references
val MidnightCanvas = ObsidianCanvas
val ElectricCyan = CyanAccent
val PeriwinkleIndigo = ElectricIndigo
