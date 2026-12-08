package ru.eventnearby.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Светлая тема
val Teal = Color(0xFF0E7C66)
val TealContainer = Color(0xFFB8EADB)
val TealDark = Color(0xFF00382C)
val Coral = Color(0xFFE8674A)
val CoralContainer = Color(0xFFFFDBD1)
val Ocean = Color(0xFF2F6690)
val OceanContainer = Color(0xFFD3E7F7)
val Paper = Color(0xFFF6F8F7)
val Ink = Color(0xFF171D1B)
val Mint = Color(0xFFDCE5E1)
val InkSoft = Color(0xFF5A6B66)

// Тёмная тема
val TealLight = Color(0xFF6FDCC2)
val TealDeep = Color(0xFF005141)
val CoralLight = Color(0xFFFFB4A1)
val CoralDeep = Color(0xFF7E2A0F)
val OceanLight = Color(0xFF9FCAEA)
val Night = Color(0xFF0E1513)
val NightSurface = Color(0xFF151D1B)
val NightSoft = Color(0xFF3F4945)
val InkLight = Color(0xFFDFE4E1)

val LightColors = lightColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    primaryContainer = TealContainer,
    onPrimaryContainer = TealDark,
    secondary = Coral,
    onSecondary = Color.White,
    secondaryContainer = CoralContainer,
    onSecondaryContainer = Color(0xFF3B0900),
    tertiary = Ocean,
    onTertiary = Color.White,
    tertiaryContainer = OceanContainer,
    onTertiaryContainer = Color(0xFF00202F),
    background = Paper,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Mint,
    onSurfaceVariant = InkSoft,
    outline = Color(0xFF8A9B96),
    outlineVariant = Color(0xFFC6D3CE),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    inverseSurface = Ink,
    inverseOnSurface = Paper,
    inversePrimary = TealLight,
    scrim = Color.Black
)

val DarkColors = darkColorScheme(
    primary = TealLight,
    onPrimary = TealDeep,
    primaryContainer = Color(0xFF0C5F4E),
    onPrimaryContainer = Color(0xFF8CF8DC),
    secondary = CoralLight,
    onSecondary = Color(0xFF5C1900),
    secondaryContainer = CoralDeep,
    onSecondaryContainer = Color(0xFFFFDBD0),
    tertiary = OceanLight,
    onTertiary = Color(0xFF01344A),
    tertiaryContainer = Color(0xFF12384F),
    onTertiaryContainer = Color(0xFFCFE6FA),
    background = Night,
    onBackground = InkLight,
    surface = NightSurface,
    onSurface = InkLight,
    surfaceVariant = NightSoft,
    onSurfaceVariant = Color(0xFFBFC9C4),
    outline = Color(0xFF89938F),
    outlineVariant = Color(0xFF3F4945),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    inverseSurface = InkLight,
    inverseOnSurface = Night,
    inversePrimary = Teal,
    scrim = Color.Black
)