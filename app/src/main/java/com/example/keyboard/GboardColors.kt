package com.example.keyboard

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

data class KeyboardPalette(
    val background: Color,
    val topBarBackground: Color,
    val normalKeyBackground: Color,
    val specialKeyBackground: Color,
    val actionKeyBackground: Color,
    val keyTextColor: Color,
    val specialKeyTextColor: Color,
    val actionKeyTextColor: Color,
    val keyBorderColor: Color,
    val voicePillBackground: Color,
    val voicePillTextColor: Color,
    val waveformColor: Color,
    val secondaryTextColor: Color
)

object GboardThemes {

    fun getPalette(themeKey: String, isDark: Boolean, colorScheme: ColorScheme): KeyboardPalette {
        return when (themeKey) {
            "amoled" -> KeyboardPalette(
                background = Color(0xFF000000),
                topBarBackground = Color(0xFF0D0E12),
                normalKeyBackground = Color(0xFF14171E),
                specialKeyBackground = Color(0xFF1E222B),
                actionKeyBackground = Color(0xFF3872E0),
                keyTextColor = Color(0xFFFFFFFF),
                specialKeyTextColor = Color(0xFFCBD5E1),
                actionKeyTextColor = Color(0xFFFFFFFF),
                keyBorderColor = Color(0xFF272C38),
                voicePillBackground = Color(0xFF1F2937),
                voicePillTextColor = Color(0xFF60A5FA),
                waveformColor = Color(0xFF38BDF8),
                secondaryTextColor = Color(0xFF94A3B8)
            )
            "light" -> KeyboardPalette(
                background = Color(0xFFECEFF4),
                topBarBackground = Color(0xFFE5E9F0),
                normalKeyBackground = Color(0xFFFFFFFF),
                specialKeyBackground = Color(0xFFD8DEE9),
                actionKeyBackground = Color(0xFF1A73E8),
                keyTextColor = Color(0xFF1A1C20),
                specialKeyTextColor = Color(0xFF2E3440),
                actionKeyTextColor = Color(0xFFFFFFFF),
                keyBorderColor = Color(0xFFD1D5DB),
                voicePillBackground = Color(0xFFE0E7FF),
                voicePillTextColor = Color(0xFF1D4ED8),
                waveformColor = Color(0xFF2563EB),
                secondaryTextColor = Color(0xFF64748B)
            )
            "slate" -> KeyboardPalette(
                background = Color(0xFF171923),
                topBarBackground = Color(0xFF1E2130),
                normalKeyBackground = Color(0xFF25293A),
                specialKeyBackground = Color(0xFF2D3247),
                actionKeyBackground = Color(0xFF6366F1),
                keyTextColor = Color(0xFFF1F5F9),
                specialKeyTextColor = Color(0xFFCBD5E1),
                actionKeyTextColor = Color(0xFFFFFFFF),
                keyBorderColor = Color(0xFF3B425A),
                voicePillBackground = Color(0xFF312E81),
                voicePillTextColor = Color(0xFFA5B4FC),
                waveformColor = Color(0xFF818CF8),
                secondaryTextColor = Color(0xFF94A3B8)
            )
            "emerald" -> KeyboardPalette(
                background = Color(0xFF102019),
                topBarBackground = Color(0xFF162D24),
                normalKeyBackground = Color(0xFF1E3C30),
                specialKeyBackground = Color(0xFF274D3E),
                actionKeyBackground = Color(0xFF10B981),
                keyTextColor = Color(0xFFECFDF5),
                specialKeyTextColor = Color(0xFFA7F3D0),
                actionKeyTextColor = Color(0xFF022C22),
                keyBorderColor = Color(0xFF305E4C),
                voicePillBackground = Color(0xFF064E3B),
                voicePillTextColor = Color(0xFF6EE7B7),
                waveformColor = Color(0xFF34D399),
                secondaryTextColor = Color(0xFF6EE7B7)
            )
            "charcoal" -> KeyboardPalette(
                background = Color(0xFF1E1F22),
                topBarBackground = Color(0xFF2B2D31),
                normalKeyBackground = Color(0xFF313338),
                specialKeyBackground = Color(0xFF383A40),
                actionKeyBackground = Color(0xFF5865F2),
                keyTextColor = Color(0xFFF2F3F5),
                specialKeyTextColor = Color(0xFFDBDEE1),
                actionKeyTextColor = Color(0xFFFFFFFF),
                keyBorderColor = Color(0xFF3F4248),
                voicePillBackground = Color(0xFF3B4054),
                voicePillTextColor = Color(0xFFB5BAC1),
                waveformColor = Color(0xFF5865F2),
                secondaryTextColor = Color(0xFF949BA4)
            )
            "samsung_dark" -> KeyboardPalette(
                background = Color(0xFF1C1C1E),
                topBarBackground = Color(0xFF242426),
                normalKeyBackground = Color(0xFF2C2C2E),
                specialKeyBackground = Color(0xFF3A3A3C),
                actionKeyBackground = Color(0xFF0381FE),
                keyTextColor = Color(0xFFFFFFFF),
                specialKeyTextColor = Color(0xFFE5E5EA),
                actionKeyTextColor = Color(0xFFFFFFFF),
                keyBorderColor = Color(0xFF38383A),
                voicePillBackground = Color(0xFF1E3A5F),
                voicePillTextColor = Color(0xFF64B5F6),
                waveformColor = Color(0xFF0381FE),
                secondaryTextColor = Color(0xFF8E8E93)
            )
            "samsung_light" -> KeyboardPalette(
                background = Color(0xFFF2F2F7),
                topBarBackground = Color(0xFFE5E5EA),
                normalKeyBackground = Color(0xFFFFFFFF),
                specialKeyBackground = Color(0xFFD1D1D6),
                actionKeyBackground = Color(0xFF0381FE),
                keyTextColor = Color(0xFF000000),
                specialKeyTextColor = Color(0xFF3C3C43),
                actionKeyTextColor = Color(0xFFFFFFFF),
                keyBorderColor = Color(0xFFC7C7CC),
                voicePillBackground = Color(0xFFD0E6FF),
                voicePillTextColor = Color(0xFF0066CC),
                waveformColor = Color(0xFF0381FE),
                secondaryTextColor = Color(0xFF6C6C70)
            )
            else -> {
                // Dynamic theme based on Material Theme
                if (isDark) {
                    KeyboardPalette(
                        background = colorScheme.surface,
                        topBarBackground = colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        normalKeyBackground = colorScheme.surfaceContainerHighest,
                        specialKeyBackground = colorScheme.surfaceContainer,
                        actionKeyBackground = colorScheme.primary,
                        keyTextColor = colorScheme.onSurface,
                        specialKeyTextColor = colorScheme.onSurfaceVariant,
                        actionKeyTextColor = colorScheme.onPrimary,
                        keyBorderColor = colorScheme.outlineVariant.copy(alpha = 0.5f),
                        voicePillBackground = colorScheme.primaryContainer,
                        voicePillTextColor = colorScheme.onPrimaryContainer,
                        waveformColor = colorScheme.primary,
                        secondaryTextColor = colorScheme.onSurfaceVariant
                    )
                } else {
                    KeyboardPalette(
                        background = colorScheme.surface,
                        topBarBackground = colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        normalKeyBackground = Color.White,
                        specialKeyBackground = colorScheme.surfaceContainerLow,
                        actionKeyBackground = colorScheme.primary,
                        keyTextColor = colorScheme.onSurface,
                        specialKeyTextColor = colorScheme.onSurfaceVariant,
                        actionKeyTextColor = colorScheme.onPrimary,
                        keyBorderColor = colorScheme.outlineVariant.copy(alpha = 0.6f),
                        voicePillBackground = colorScheme.primaryContainer,
                        voicePillTextColor = colorScheme.onPrimaryContainer,
                        waveformColor = colorScheme.primary,
                        secondaryTextColor = colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
