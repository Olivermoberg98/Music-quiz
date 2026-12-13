package com.example.musikquiz.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.musikquiz.R

/*
 * Two variable fonts (Open Font License, bundled so they work offline):
 * - Bricolage Grotesque: display, headlines, titles and big numbers. Characterful, poster-like.
 * - Figtree: body text, labels and buttons. Friendly and very legible at small sizes.
 */

private fun bricolage(weight: Int, opticalSize: Float) = Font(
    R.font.bricolage_grotesque,
    FontWeight(weight),
    variationSettings =
    FontVariation.Settings(
        FontVariation.weight(weight),
        // Larger optical sizes have tighter spacing and more contrast, made for big text
        FontVariation.Setting("opsz", opticalSize)
    )
)

private fun figtree(weight: Int) = Font(
    R.font.figtree,
    FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight))
)

/** Bricolage Grotesque for large sizes (display, numbers). */
val DisplayFont = FontFamily(bricolage(700, 96f), bricolage(800, 96f))

/** Bricolage Grotesque tuned for headline and title sizes. */
val HeadlineFont = FontFamily(bricolage(600, 32f), bricolage(700, 32f), bricolage(800, 32f))

val BodyFont = FontFamily(figtree(400), figtree(500), figtree(600), figtree(700))

private fun display(size: Int, lineHeight: Int, tracking: Double) = TextStyle(
    fontFamily = DisplayFont,
    fontWeight = FontWeight.ExtraBold,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = tracking.em
)

private fun headline(size: Int, lineHeight: Int, weight: FontWeight = FontWeight.Bold) = TextStyle(
    fontFamily = HeadlineFont,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = (-0.01).em
)

private fun body(
    size: Int,
    lineHeight: Int,
    weight: FontWeight = FontWeight.Normal,
    tracking: Double = 0.0
) = TextStyle(
    fontFamily = BodyFont,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = tracking.em
)

val Typography =
    Typography(
        displayLarge = display(64, 68, -0.03),
        displayMedium = display(48, 52, -0.025),
        displaySmall = display(38, 44, -0.02),
        headlineLarge = headline(32, 38, FontWeight.ExtraBold),
        headlineMedium = headline(28, 34),
        headlineSmall = headline(24, 30),
        titleLarge = headline(22, 28),
        titleMedium = body(17, 24, FontWeight.SemiBold),
        titleSmall = body(15, 20, FontWeight.SemiBold),
        bodyLarge = body(16, 24),
        bodyMedium = body(14, 20),
        bodySmall = body(12, 16, FontWeight.Medium, 0.01),
        labelLarge = body(15, 20, FontWeight.Bold, 0.01),
        labelMedium = body(12, 16, FontWeight.SemiBold, 0.03),
        labelSmall = body(11, 16, FontWeight.SemiBold, 0.04)
    )
