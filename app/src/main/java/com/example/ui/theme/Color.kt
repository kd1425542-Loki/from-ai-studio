package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Deep Midnight Glassmorphism & Neon Territory Palette (Conquest Runner)
val WaterOceanBg = Color(0xFF060A14)             // Deep midnight navy-black base
val WaterGlassSurface = Color(0xBD121C2D)        // Translucent frosted dark navy glass
val WaterGlassElevated = Color(0xD6182438)       // Elevated frosted glass surface
val WaterGlassMapHud = Color(0xC90F1726)         // Map overlay HUD glass
val WaterGlassBar = Color(0xD90E1624)            // Top/Bottom bar frosted glass
val WaterGlassClear = Color(0x22FFFFFF)          // Specular highlight tint
val WaterGlassBorder = Color(0x47FFFFFF)         // Crisp translucent glass edge
val WaterGlassSpecularTop = Color(0x70FFFFFF)    // Top-edge luminous rim
val WaterGlassSpecularBottom = Color(0x2864748B) // Bottom subtle edge

// Core Interactive & Territory Accents
val BeRealWhite = Color(0xFFFFFFFF)
val BeRealBlack = Color(0xFF060A14)
val AppleWaterDrop = Color(0xFF5AC8FA)           // Electric sky blue (Player territory & active tab)
val AppleWaterDropGlow = Color(0x4438BDF8)
val AppleWaterDropLight = Color(0xFF7DD3FC)
val AppleWaterDropDeep = Color(0xFF0284C7)
val AppleWaterTeal = Color(0xFF38BDF8)
val GoldAccent = Color(0xFFFBBF24)               // Crown & Trophy gold
val PurpleGlowAccent = Color(0xFFC084FC)         // Lavender-purple CTA rim glow

// Faction Colors (Matching Map Polygons)
val RivalRed = Color(0xFFEF4444)                 // Vortex Red territory
val RivalRedGlow = Color(0x38EF4444)
val RivalOrange = Color(0xFFA855F7)              // Solaris Violet/Purple territory
val RivalOrangeGlow = Color(0x38A855F7)

// Neutral / Grid
val NeutralTerritory = Color(0xFF64748B)
val NeutralTerritoryGlow = Color(0x2864748B)

// Typography
val TextPrimary = Color(0xFFF8FAFC)              // Crisp white
val TextSecondary = Color(0xFFCBD5E1)            // Light cool grey
val TextMuted = Color(0xFF94A3B8)                // Muted slate grey

// Text over dark map/canvas
val OnBlackTextPrimary = Color(0xFFF8FAFC)
val OnBlackTextSecondary = Color(0xFFCBD5E1)
val OnBlackAccent = AppleWaterDrop

// GPS Signal Status
val GpsGood = Color(0xFF38BDF8)                  // Active sky-blue signal
val GpsWeak = Color(0xFFFBBF24)
val GpsSearching = Color(0xFFEF4444)

// Semantic Aliases
val NeonGreen = AppleWaterDrop
val NeonGreenGlow = AppleWaterDropGlow
val NeonGreenDark = AppleWaterDropDeep
val CyberDarkBg = WaterOceanBg
val CyberDarkSurface = WaterGlassSurface
val CyberDarkSurfaceElevated = WaterGlassElevated
val CyberDarkBorder = WaterGlassBorder
val CyberCyan = AppleWaterDrop
val CyberPurple = PurpleGlowAccent
