package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Core Obsidian & Deep Navy Surfaces
val StudioObsidian = Color(0xFF07090F)
val StudioNavy = Color(0xFF0E1320)
val StudioSurface = Color(0xFF141B2D)
val StudioSurfaceHigh = Color(0xFF1B243B)
val StudioSurfaceHighest = Color(0xFF232F4C)
val StudioBorder = Color(0xFF2A3859)
val StudioBorderSubtle = Color(0xFF1D2740)

// Text Colors
val StudioTextPrimary = Color(0xFFF3F6FF)
val StudioTextSecondary = Color(0xFF9EB0D1)
val StudioTextMuted = Color(0xFF6B7D9E)

// Cinematic Purple & Electric Blue Accents
val StudioViolet = Color(0xFF8B5CF6)
val StudioVioletDeep = Color(0xFF6D28D9)
val StudioVioletSoft = Color(0xFF321E5A)
val StudioCyan = Color(0xFF38BDF8)
val StudioBlue = Color(0xFF2563EB)
val StudioBlueSoft = Color(0xFF122C52)
val StudioMagenta = Color(0xFFC084FC)

// Semantic Status Colors
val StudioEmerald = Color(0xFF10B981)
val StudioEmeraldSoft = Color(0xFF0D2E26)
val StudioAmber = Color(0xFFF59E0B)
val StudioAmberSoft = Color(0xFF33250B)
val StudioRose = Color(0xFFF43F5E)
val StudioRoseSoft = Color(0xFF3A121D)

// Signature Gradients
val StudioPrimaryGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF7C3AED), Color(0xFF2563EB))
)
val StudioAccentGradient = Brush.horizontalGradient(
    colors = listOf(Color(0xFF8B5CF6), Color(0xFF38BDF8))
)
val StudioCardGlowGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF1C1638), Color(0xFF0F1B33))
)
val StudioHeroOverlay = Brush.verticalGradient(
    colors = listOf(Color(0x1807090F), Color(0xB007090F), Color(0xF507090F))
)
