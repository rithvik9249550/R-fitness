package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core Obsidian & Midnight Atmosphere
val ObsidianBlack = Color(0xFF04070F)
val MidnightNavy = Color(0xFF081224)
val DeepSapphire = Color(0xFF0D2040)
val VoidIndigo = Color(0xFF090F22)

// Silver-White & Ice Ink Hierarchy
val SilverWhite = Color(0xFFF8FAFC)
val IceSilver = Color(0xFFE2E8F0)
val MistGray = Color(0xFFCBD5E1)
val SlateMuted = Color(0xFF8AA0BC)
val DeepSlate = Color(0xFF5A718F)

// Signature Ultra Instinct Electric Blue Aura
val AuraBlue = Color(0xFF38BDF8)
val AuraCyan = Color(0xFF22D3EE)
val AuraGlow = Color(0xFF7DD3FC)

// Semantic Status Tokens
val StatusCompleted = Color(0xFF34D399)   // Green
val StatusPartial = Color(0xFFFBBF24)     // Yellow
val StatusMissed = Color(0xFFF87171)      // Red
val StatusRest = Color(0xFF38BDF8)        // Blue

// Accent Presets for Liquid Glass Studio
data class AccentPreset(
    val id: String,
    val label: String,
    val primary: Color,
    val secondary: Color
)

val AccentPresets = listOf(
    AccentPreset("aura_blue", "Aura Blue", Color(0xFF38BDF8), Color(0xFF818CF8)),
    AccentPreset("ultra_silver", "Ultra Silver", Color(0xFFE2E8F0), Color(0xFF38BDF8)),
    AccentPreset("plasma_cyan", "Plasma Cyan", Color(0xFF22D3EE), Color(0xFF34D399)),
    AccentPreset("royal_pulse", "Royal Pulse", Color(0xFF60A5FA), Color(0xFF2563EB)),
    AccentPreset("violet_drift", "Violet Drift", Color(0xFFA78BFA), Color(0xFF38BDF8)),
    AccentPreset("emerald_calm", "Emerald Calm", Color(0xFF34D399), Color(0xFF22D3EE))
)

// Built-in Gradient Background Presets
data class GradientPreset(
    val id: String,
    val label: String,
    val topColor: Color,
    val midColor: Color,
    val bottomColor: Color,
    val auraColor: Color
)

val GradientPresets = listOf(
    GradientPreset(
        id = "ultra_instinct",
        label = "Ultra Instinct",
        topColor = Color(0xFF04070F),
        midColor = Color(0xFF0A1630),
        bottomColor = Color(0xFF03050B),
        auraColor = Color(0xFF38BDF8)
    ),
    GradientPreset(
        id = "arctic_eclipse",
        label = "Arctic Eclipse",
        topColor = Color(0xFF030B14),
        midColor = Color(0xFF092338),
        bottomColor = Color(0xFF02060B),
        auraColor = Color(0xFF22D3EE)
    ),
    GradientPreset(
        id = "obsidian_pulse",
        label = "Obsidian Pulse",
        topColor = Color(0xFF030306),
        midColor = Color(0xFF0D111C),
        bottomColor = Color(0xFF020204),
        auraColor = Color(0xFF94A3B8)
    ),
    GradientPreset(
        id = "cosmos_indigo",
        label = "Cosmos Indigo",
        topColor = Color(0xFF070514),
        midColor = Color(0xFF151238),
        bottomColor = Color(0xFF05040D),
        auraColor = Color(0xFF818CF8)
    ),
    GradientPreset(
        id = "jade_abyss",
        label = "Jade Abyss",
        topColor = Color(0xFF030D0D),
        midColor = Color(0xFF082423),
        bottomColor = Color(0xFF020808),
        auraColor = Color(0xFF34D399)
    )
)

fun accentById(id: String): AccentPreset =
    AccentPresets.firstOrNull { it.id == id } ?: AccentPresets.first()

fun gradientById(id: String): GradientPreset =
    GradientPresets.firstOrNull { it.id == id } ?: GradientPresets.first()
