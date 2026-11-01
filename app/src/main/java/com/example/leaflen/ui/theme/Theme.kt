package com.example.leaflen.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = Green900,
    onPrimary = Color.White,
    primaryContainer = Green100,
    onPrimaryContainer = Green950,
    // NavigationBar dùng secondaryContainer cho chỉ báo tab đang chọn
    secondary = Green900,
    onSecondary = Color.White,
    secondaryContainer = Green100,
    onSecondaryContainer = Green950,
    tertiary = Amber,
    onTertiary = AmberInk,
    background = Color.White,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Mist,
    onSurfaceVariant = InkMuted,
    surfaceTint = Green900,
    // Thiết kế dùng nền trắng + viền, không phủ màu lên surface
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Mist,
    surfaceContainerHighest = MistDeep,
    outline = Line,
    outlineVariant = LineSoft
)

private val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

/**
 * Thiết kế mới có bản sáng, nên chưa theo dark mode hệ thống và tắt dynamic color
 * (màu hình nền Android 12+ sẽ đè mất màu thương hiệu).
 */
@Composable
fun LeafLenTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalExtendedColors provides LightExtendedColors) {
        MaterialTheme(
            colorScheme = LightColorScheme,
            typography = Typography,
            shapes = Shapes,
            content = content
        )
    }
}

object LeafLensTheme {
    val extendedColors: ExtendedColors
        @Composable @ReadOnlyComposable
        get() = LocalExtendedColors.current
}
