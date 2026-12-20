package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Still — Calm architectural monochrome with warm muted amber accent
val Obsidian = Color(0xFF0E1011)
val Charcoal = Color(0xFF16191B)
val Graphite = Color(0xFF1F2326)
val SlateSurface = Color(0xFF282D31)
val SlateBorder = Color(0xFF343A3F)
val Alabaster = Color(0xFFF4F3EF)
val Stone = Color(0xFFE7E4DC)
val Linen = Color(0xFFF9F8F5)
val Ink = Color(0xFF17191A)
val InkMuted = Color(0xFF5D6266)
val AlabasterMuted = Color(0xFFA7ACB0)

// Monochrome accent tokens (calm muted white/silver on dark, charcoal on light)
val MonoLight = Color(0xFFC8CACC)
val MonoDark = Color(0xFF3A3D40)
val MonoContainerDark = Color(0xFF222528)
val MonoContainerLight = Color(0xFFE0DDD6)

// Warm muted amber / brass accent (kept for optional user drawer text preset)
val WarmBrass = Color(0xFFD4B483)
val WarmBrassDark = Color(0xFF8C6B32)
val WarmBrassContainerDark = Color(0xFF3A3122)
val WarmBrassContainerLight = Color(0xFFF0E5D1)

// Semantic feedback
val QuietSage = Color(0xFF7FA38D)
val QuietTerracotta = Color(0xFFC47A6C)

// Curated color presets for drawer customization
data class ColorPreset(val label: String, val argb: Long)

val DrawerBackgroundPresets = listOf(
    ColorPreset("System", -1L),
    ColorPreset("Obsidian", 0xFF0E1011),
    ColorPreset("Slate", 0xFF1A2024),
    ColorPreset("Espresso", 0xFF1A1614),
    ColorPreset("Forest", 0xFF141C18),
    ColorPreset("Alabaster", 0xFFF4F3EF),
    ColorPreset("Paper", 0xFFEDE8DF),
    ColorPreset("Mist", 0xFFE6EAEC),
)

val DrawerTextPresets = listOf(
    ColorPreset("System", -1L),
    ColorPreset("Alabaster", 0xFFF4F3EF),
    ColorPreset("Warm Brass", 0xFFD4B483),
    ColorPreset("Mist", 0xFFC5CFD4),
    ColorPreset("Ink", 0xFF17191A),
    ColorPreset("Stone", 0xFF474A4D),
    ColorPreset("Sage", 0xFFA2C4AF),
    ColorPreset("Terracotta", 0xFFD89C8F),
)
