package com.example.leaflen.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Token lấy từ ghi chú n1 trên canvas thiết kế (link trong CLAUDE.md)

val Green900 = Color(0xFF1F4D2E)       // primary
val Green950 = Color(0xFF10301C)       // onPrimaryContainer
val Green100 = Color(0xFFDCEBE0)       // primaryContainer
val Ink = Color(0xFF16241A)            // onSurface
val InkMuted = Color(0xFF55665A)       // onSurfaceVariant
val Mist = Color(0xFFF2F6F1)           // surfaceVariant
val MistDeep = Color(0xFFEDF1EC)
val Line = Color(0xFFD9E2D8)           // outline
val LineSoft = Color(0xFFE7EDE7)       // divider

val Amber = Color(0xFFE8B931)          // accent (badge)
val AmberInk = Color(0xFF3D2F00)

/** Màu ngữ nghĩa ngoài Material 3: card bệnh, card khoẻ, banner mất mạng. */
@Immutable
data class ExtendedColors(
    val warning: Color,
    val onWarningContainer: Color,
    val warningContainer: Color,
    val warningBorder: Color,
    val success: Color,
    val successContainer: Color,
    val successBorder: Color,
    val info: Color,
    val infoContainer: Color,
    val infoBorder: Color,
    val accent: Color,
    val onAccent: Color
)

val LightExtendedColors = ExtendedColors(
    warning = Color(0xFFB4530A),
    onWarningContainer = Color(0xFF8A3E06),
    warningContainer = Color(0xFFFDF6EF),
    warningBorder = Color(0xFFE7CDB4),
    success = Green900,
    successContainer = Color(0xFFEEF5EF),
    successBorder = Color(0xFFB9D3C0),
    info = Color(0xFF1C4D6B),
    infoContainer = Color(0xFFEDF4F8),
    infoBorder = Color(0xFFC3D4E0),
    accent = Amber,
    onAccent = AmberInk
)
