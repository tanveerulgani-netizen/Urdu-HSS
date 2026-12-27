package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Govt. Urdu Higher Secondary School — Bright & Colorful Light Mode Palette
val RoyalNavy = Color(0xFF1D4ED8)        // Vibrant Royal Sapphire Blue (primary)
val OnRoyalNavy = Color(0xFFFFFFFF)
val SoftNavyTint = Color(0xFFDBEAFE)     // Soft Sky Blue container
val OnSoftNavyTint = Color(0xFF102A6B)

val HeritageGold = Color(0xFFD97706)     // Radiant Amber Saffron (secondary)
val OnHeritageGold = Color(0xFFFFFFFF)
val SoftGoldTint = Color(0xFFFEF3C7)     // Soft Sunlit Cream container
val OnSoftGoldTint = Color(0xFF78350F)

val ScholarMaroon = Color(0xFFBE123C)    // Lively Berry Rose (tertiary)
val OnScholarMaroon = Color(0xFFFFFFFF)
val SoftMaroonTint = Color(0xFFFFE4E6)   // Soft Blush Rose container
val OnSoftMaroonTint = Color(0xFF881337)

// Extra bright accents for periods, notice board, timetable & events
val EmeraldAccent = Color(0xFF047857)
val SoftEmeraldTint = Color(0xFFD1FAE5)
val OnSoftEmeraldTint = Color(0xFF064E3B)

val IndigoAccent = Color(0xFF4338CA)
val SoftIndigoTint = Color(0xFFE0E7FF)
val OnSoftIndigoTint = Color(0xFF1E1B4B)

val ParchmentBg = Color(0xFFF5F8FD)      // Bright soft cloud-white background
val InkNavy = Color(0xFF0F172A)          // Crisp dark slate text
val CrispIvory = Color(0xFFFFFFFF)       // Pure white elevated cards
val WarmParchmentVariant = Color(0xFFEAF1FB)
val MutedSlate = Color(0xFF475569)       // Clear secondary slate text
val HairlineParchment = Color(0xFFCBD7E6)
val SoftParchmentOutline = Color(0xFFDCE6F4)

val CrimsonError = Color(0xFFDC2626)
val CrimsonContainer = Color(0xFFFEE2E2)
val OnCrimsonContainer = Color(0xFF7F1D1D)

// Retained dark token names mapped to balanced colors for compatibility
val NavyLight = RoyalNavy
val OnNavyDark = OnRoyalNavy
val NavyContainerDark = SoftNavyTint
val OnNavyContainerDark = OnSoftNavyTint

val GoldLight = HeritageGold
val OnGoldDark = OnHeritageGold
val GoldContainerDark = SoftGoldTint
val OnGoldContainerDark = OnSoftGoldTint

val MaroonLight = ScholarMaroon
val OnMaroonDark = OnScholarMaroon
val MaroonContainerDark = SoftMaroonTint
val OnMaroonContainerDark = OnSoftMaroonTint

val MidnightBgDark = ParchmentBg
val IvoryLightDark = InkNavy
val CardNavyDark = CrispIvory
val CardElevatedNavyDark = WarmParchmentVariant
val MutedLightSlate = MutedSlate
val OutlineNavyDark = HairlineParchment
val SoftOutlineNavyDark = SoftParchmentOutline

// Curated vibrant subject swatches for timetable & courses
val CourseColorOptions: List<Long> = listOf(
    0xFF1D4ED8, // Royal Sapphire
    0xFFD97706, // Radiant Amber
    0xFFBE123C, // Berry Rose
    0xFF047857, // Emerald Teal
    0xFF4338CA, // Royal Indigo
    0xFF0369A1, // Sky Azure
    0xFF7C3AED, // Vivid Violet
    0xFFEA580C, // Warm Tangerine
)
