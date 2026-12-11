package com.picstudio64.editor.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val StudioBg = Color(0xFF0E1014)
val StudioSurface = Color(0xFF161A22)
val StudioPanel = Color(0xFF1D222D)
val StudioCard = Color(0xFF252B38)
val StudioAccent = Color(0xFF7C6CFF)
val StudioCyan = Color(0xFF00D4FF)
val StudioPink = Color(0xFFFF4D8D)
val StudioTextPrimary = Color(0xFFF3F5FA)
val StudioTextMuted = Color(0xFF96A0B5)
val StudioBorder = Color(0xFF2E3545)

private val DarkStudioScheme = darkColorScheme(
    primary = StudioAccent,
    onPrimary = Color.White,
    secondary = StudioCyan,
    onSecondary = Color(0xFF06131A),
    tertiary = StudioPink,
    background = StudioBg,
    onBackground = StudioTextPrimary,
    surface = StudioSurface,
    onSurface = StudioTextPrimary,
    surfaceVariant = StudioPanel,
    onSurfaceVariant = StudioTextMuted,
    outline = StudioBorder
)

private val StudioTypography = Typography(
    headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, color = StudioTextPrimary),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = StudioTextPrimary),
    labelLarge = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = StudioTextPrimary),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, color = StudioTextMuted),
    bodyMedium = TextStyle(fontSize = 14.sp, color = StudioTextPrimary)
)

@Composable
fun PicStudio64Theme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkStudioScheme,
        typography = StudioTypography,
        content = content
    )
}
