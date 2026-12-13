package com.example.musikquiz.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import com.example.musikquiz.R

// Trajan is the app's display font (titles, mode names); body text uses the system font.
val Trajan = FontFamily(Font(R.font.trajanbold))

private val Default = Typography()

val Typography =
    Typography(
        displaySmall = Default.displaySmall.copy(
            fontFamily = Trajan,
            fontSize = 34.sp,
            lineHeight = 42.sp
        ),
        headlineMedium = Default.headlineMedium.copy(fontFamily = Trajan),
        headlineSmall = Default.headlineSmall.copy(fontFamily = Trajan),
        titleLarge = Default.titleLarge.copy(
            fontFamily = Trajan,
            fontSize = 24.sp,
            lineHeight = 30.sp
        ),
        bodyLarge =
        TextStyle(
            fontSize = 16.sp,
            lineHeight = 24.sp,
            letterSpacing = 0.5.sp
        )
    )
