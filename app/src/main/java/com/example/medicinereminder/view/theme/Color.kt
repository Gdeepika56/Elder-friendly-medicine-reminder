package com.example.medicinereminder.view.theme

import androidx.compose.ui.graphics.Color

// Brand teal — primary actions, headers, selected states. Darkened slightly from the
// original 0xFF2E7D6B so white text on it clears WCAG-AA (4.5:1) with margin.
val TealPrimary = Color(0xFF1F6F5C)
val TealPrimaryDark = Color(0xFF154A3D)
val TealPrimaryLight = Color(0xFFDCEEE8)

// Semantic action colors. Each is always paired with an icon or label in the UI —
// color is never the only signal, since some elderly users have reduced color vision.
val SuccessGreen = TealPrimary
val WarningAmber = Color(0xFFAD5700)
val DangerRed = Color(0xFFB3261E)

// Text and surface tones, chosen to hold >= 4.5:1 contrast against SurfaceBackground/White.
val TextPrimary = Color(0xFF1A1A1A)
val TextSecondary = Color(0xFF4A4A4A)
val TextMuted = Color(0xFF6B6B6B)
val SurfaceBackground = Color(0xFFFAF7FC)
val SurfaceCard = Color(0xFFFFFFFF)
val DividerColor = Color(0xFFE0DCE5)
val UnselectedChip = Color(0xFFE7E2ED)
