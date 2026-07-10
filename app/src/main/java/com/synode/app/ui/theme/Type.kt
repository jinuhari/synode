package com.synode.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Using slightly more weight (300/Light or 400/Normal) as requested, default was 100
val Typography = Typography(
    displayLarge = TextStyle(
        fontWeight = FontWeight(300),
        fontSize = 57.sp
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight(300),
        fontSize = 28.sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight(300),
        fontSize = 22.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight(300),
        fontSize = 16.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight(300),
        fontSize = 16.sp,
        letterSpacing = 0.5.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight(300),
        fontSize = 14.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight(300),
        fontSize = 14.sp
    )
)
