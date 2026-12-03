package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Minimalist Graphite & Deep Charcoal Theme Colors
val NuviaBackground = Color(0xFF0C0D12)       // Deep Charcoal
val NuviaSurface = Color(0xFF14161F)          // Graphite
val NuviaSurfaceVariant = Color(0xFF1B1E29)   // Elevated Graphite
val NuviaCardBg = Color(0xFF151722)           // Minimal Card Graphite
val NuviaCardBorder = Color(0xFF272B3B)       // Subtle Border

// Primary Violet Accent Lighting (with harmonized legacy tokens)
val NuviaViolet = Color(0xFF8B5CF6)
val NuviaVioletGlow = Color(0xFFA78BFA)
val NuviaVioletSoft = Color(0xFF211B36)

val NuviaCyan = Color(0xFFA78BFA)             // Harmonized subtle violet-iris accent
val NuviaCyanGlow = Color(0xFFC4B5FD)
val NuviaCyanDark = Color(0xFF6D28D9)

val NuviaPurple = Color(0xFF8B5CF6)
val NuviaPurpleGlow = Color(0xFFC084FC)
val NuviaPurpleDark = Color(0xFF5B21B6)

// Text Colors
val NuviaTextPrimary = Color(0xFFF8FAFC)      // Crisp White
val NuviaTextSecondary = Color(0xFFA1A8B8)    // Muted Cool Silver
val NuviaTextMuted = Color(0xFF6B7284)        // Subtle Graphite Text

// Status & Special Colors
val NuviaSuccess = Color(0xFF10B981)
val NuviaWarning = Color(0xFFF59E0B)
val NuviaError = Color(0xFFEF4444)
val NuviaGold = Color(0xFFEAB308)

// Gradients
val NuviaCyanPurpleGradient = Brush.horizontalGradient(
    colors = listOf(NuviaVioletGlow, NuviaViolet)
)

val NuviaHeroGradient = Brush.verticalGradient(
    colors = listOf(Color(0xFF171924), Color(0xFF0C0D12))
)

val NuviaCardGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF1A1D2B), Color(0xFF12141D))
)

val NuviaGlassGradient = Brush.verticalGradient(
    colors = listOf(Color(0x228B5CF6), Color(0x0D6D28D9))
)
