package com.tasbeeh.app

import androidx.compose.ui.graphics.Color

enum class ThemeAccess { FREE, REWARDED, PREMIUM }

/** Semantic design tokens. These describe a visual language, not a particular screen or component. */
data class ThemeTokens(
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val primary: Color,
    val secondary: Color,
    val accent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textOnPrimary: Color,
    val divider: Color,
    val error: Color,
    val success: Color,
    val gradient: List<Color>
)

data class ThemeDefinition(
    val id: String,
    val displayName: String,
    val access: ThemeAccess,
    val tokens: ThemeTokens
)

/** Single source of truth for available themes and their future access metadata. */
object ThemeRegistry {
    const val DEFAULT_ID = "default"

    val all: List<ThemeDefinition> = listOf(
        theme("default", "الافتراضي", Color(0xFF6D28D9), Color(0xFFDB2777), Color(0xFF2E1065), Color(0xFFFDF4FF), Color(0xFFF3E8FF), Color(0xFFD8B4FE)),
        theme("dark", "داكن", Color(0xFF101114), Color(0xFF202124), Color(0xFF1B1B1F), Color(0xFFF4EFF7), Color(0xFFD0C7D8), Color(0xFFBB86FC)),
        theme("ocean", "المحيط", Color(0xFF075985), Color(0xFF06B6D4), Color(0xFF062C43), Color(0xFFE0F7FF), Color(0xFFA5E5F5), Color(0xFF22D3EE), ThemeAccess.REWARDED),
        theme("forest", "الغابة", Color(0xFF14532D), Color(0xFF22C55E), Color(0xFF0B2D1A), Color(0xFFE9FFF0), Color(0xFFB8E8C7), Color(0xFF86EFAC), ThemeAccess.REWARDED),
        theme("sunset", "الغروب", Color(0xFF7C2D5C), Color(0xFFF97316), Color(0xFF4A1736), Color(0xFFFFF7ED), Color(0xFFFED7AA), Color(0xFFFBBF24), ThemeAccess.REWARDED),
        minimalTheme()
    )

    val default: ThemeDefinition get() = all.first { it.id == DEFAULT_ID }

    fun find(id: String?): ThemeDefinition? = all.firstOrNull { it.id == id }
    fun resolve(id: String?): ThemeDefinition = find(id) ?: default
    fun fromLegacyIndex(index: Int): ThemeDefinition = all.getOrElse(index) { default }

    private fun theme(
        id: String,
        displayName: String,
        start: Color,
        end: Color,
        surface: Color,
        textPrimary: Color,
        textSecondary: Color,
        accent: Color,
        access: ThemeAccess = ThemeAccess.FREE
    ) = ThemeDefinition(
        id = id,
        displayName = displayName,
        access = access,
        tokens = ThemeTokens(
            background = start,
            surface = surface,
            surfaceVariant = surface.copy(alpha = 0.84f),
            primary = accent,
            secondary = end,
            accent = accent,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            textOnPrimary = if (id == "sunset") Color(0xFF3A1606) else Color.White,
            divider = textPrimary.copy(alpha = 0.18f),
            error = Color(0xFFFF6B6B),
            success = Color(0xFF4ADE80),
            gradient = listOf(start, end)
        )
    )

    private fun minimalTheme() = ThemeDefinition(
        id = "minimal",
        displayName = "بسيط",
        access = ThemeAccess.FREE,
        tokens = ThemeTokens(
            background = Color(0xFFF7F7F7), surface = Color.White, surfaceVariant = Color(0xFFEEEEEE),
            primary = Color(0xFF252525), secondary = Color(0xFF6B7280), accent = Color(0xFF3B82F6),
            textPrimary = Color(0xFF18181B), textSecondary = Color(0xFF52525B), textOnPrimary = Color.White,
            divider = Color(0xFFE4E4E7), error = Color(0xFFDC2626), success = Color(0xFF16A34A),
            gradient = listOf(Color(0xFFF7F7F7), Color(0xFFE5E7EB))
        )
    )
}
