package ru.eventnearby.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import ru.eventnearby.R

val Montserrat = FontFamily(
    Font(R.font.montserrat_regular, FontWeight.Normal),
    Font(R.font.montserrat_medium, FontWeight.Medium),
    Font(R.font.montserrat_semibold, FontWeight.SemiBold),
    Font(R.font.montserrat_bold, FontWeight.Bold)
)

private fun montserrat(
    weight: FontWeight,
    size: Int,
    lineHeight: Int
) = TextStyle(
    fontFamily = Montserrat,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp
)

val AppTypography = Typography(
    displayLarge = montserrat(FontWeight.Bold, 52, 60),
    displayMedium = montserrat(FontWeight.Bold, 42, 52),
    displaySmall = montserrat(FontWeight.SemiBold, 34, 42),

    headlineLarge = montserrat(FontWeight.SemiBold, 30, 38),
    headlineMedium = montserrat(FontWeight.SemiBold, 26, 34),
    headlineSmall = montserrat(FontWeight.SemiBold, 22, 30),

    titleLarge = montserrat(FontWeight.SemiBold, 20, 28),
    titleMedium = montserrat(FontWeight.Medium, 16, 24),
    titleSmall = montserrat(FontWeight.Medium, 14, 20),

    bodyLarge = montserrat(FontWeight.Normal, 16, 24),
    bodyMedium = montserrat(FontWeight.Normal, 14, 21),
    bodySmall = montserrat(FontWeight.Normal, 12, 17),

    labelLarge = montserrat(FontWeight.Medium, 14, 20),
    labelMedium = montserrat(FontWeight.Medium, 12, 16),
    labelSmall = montserrat(FontWeight.Medium, 11, 15)
)