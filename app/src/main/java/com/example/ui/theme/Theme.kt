package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.AppSettings
import com.example.data.ThemeMode

private val PulseShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun PulseReelTheme(
    settings: AppSettings = AppSettings(),
    dynamicAccentOverride: Color? = null,
    content: @Composable () -> Unit
) {
    val accent = dynamicAccentOverride ?: Color(settings.customAccentHex)
    val onAccent = if ((accent.red * 0.299f + accent.green * 0.587f + accent.blue * 0.114f) > 0.62f) {
        Color(0xFF0A0C12)
    } else {
        Color.White
    }

    val colorScheme = when (settings.themeMode) {
        ThemeMode.LIGHT -> lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accent.copy(alpha = 0.14f),
            onPrimaryContainer = Color(0xFF141724),
            secondary = PulseViolet,
            onSecondary = Color.White,
            tertiary = PulseCyan,
            background = LightBg,
            onBackground = Color(0xFF111420),
            surface = LightSurface,
            onSurface = Color(0xFF111420),
            surfaceVariant = LightSurfaceHigh,
            onSurfaceVariant = Color(0xFF555D74),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF3F5FA),
            surfaceContainer = Color(0xFFECEFF6),
            surfaceContainerHigh = Color(0xFFE3E7F2),
            surfaceContainerHighest = Color(0xFFD8DDEB),
            outline = Color(0xFFBCC4D6),
            outlineVariant = Color(0xFFD8DFEE)
        )
        ThemeMode.AMOLED -> darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accent.copy(alpha = 0.22f),
            onPrimaryContainer = Color.White,
            secondary = PulseCyan,
            onSecondary = Color(0xFF041016),
            tertiary = PulseViolet,
            background = AmoledBg,
            onBackground = Color(0xFFF4F6FB),
            surface = AmoledSurface,
            onSurface = Color(0xFFF4F6FB),
            surfaceVariant = AmoledSurfaceHigh,
            onSurfaceVariant = Color(0xFF9EA6BD),
            surfaceContainerLowest = Color(0xFF000000),
            surfaceContainerLow = Color(0xFF0A0C10),
            surfaceContainer = Color(0xFF11141C),
            surfaceContainerHigh = Color(0xFF181C26),
            surfaceContainerHighest = Color(0xFF222736),
            outline = Color(0xFF31384D),
            outlineVariant = Color(0xFF1F2433)
        )
        ThemeMode.DARK, ThemeMode.CUSTOM -> darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accent.copy(alpha = 0.22f),
            onPrimaryContainer = Color.White,
            secondary = PulseCyan,
            onSecondary = Color(0xFF041016),
            tertiary = PulseViolet,
            background = ObsidianBg,
            onBackground = Color(0xFFF4F6FB),
            surface = ObsidianSurface,
            onSurface = Color(0xFFF4F6FB),
            surfaceVariant = ObsidianSurfaceHigh,
            onSurfaceVariant = Color(0xFFA0A8BF),
            surfaceContainerLowest = Color(0xFF07090E),
            surfaceContainerLow = Color(0xFF0F131D),
            surfaceContainer = Color(0xFF151926),
            surfaceContainerHigh = Color(0xFF1D2233),
            surfaceContainerHighest = Color(0xFF272E42),
            outline = Color(0xFF363E54),
            outlineVariant = Color(0xFF23283A)
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = buildAppTypography(isArabic = settings.language == AppLanguage.ARABIC),
        shapes = PulseShapes,
        content = content
    )
}

@Composable
fun MyApplicationTheme(content: @Composable () -> Unit) {
    PulseReelTheme(content = content)
}
