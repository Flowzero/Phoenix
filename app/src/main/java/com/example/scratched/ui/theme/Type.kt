package com.example.scratched.ui.theme

import androidx.compose.material3.Typography as MaterialTypography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private fun phoenixText(size: Int, lineHeight: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
        letterSpacing = 0.sp
    )

val Typography = MaterialTypography(
    displaySmall = phoenixText(36, 42, FontWeight.Bold),
    headlineMedium = phoenixText(28, 34, FontWeight.Bold),
    titleLarge = phoenixText(22, 28, FontWeight.Bold),
    titleMedium = phoenixText(17, 23, FontWeight.SemiBold),
    titleSmall = phoenixText(15, 21, FontWeight.SemiBold),
    bodyLarge = phoenixText(16, 24),
    bodyMedium = phoenixText(14, 20),
    bodySmall = phoenixText(12, 17),
    labelLarge = phoenixText(14, 18, FontWeight.SemiBold),
    labelMedium = phoenixText(12, 16, FontWeight.SemiBold),
    labelSmall = phoenixText(11, 15, FontWeight.Medium)
)
