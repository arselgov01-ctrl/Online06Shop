package ru.online06.shop.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/*
 * Типографика приложения.
 *
 * Шрифт: системный без засечек — ноль лишних килобайт в APK и мгновенный старт.
 * Если захотите свой шрифт (например, Inter или Manrope):
 *   1) положите .ttf в app/src/main/res/font/
 *   2) создайте FontFamily(Font(R.font.inter_regular), ...)
 *   3) подставьте его в единый val DEFAULT_FONT_FAMILY ниже.
 */
private val DEFAULT_FONT_FAMILY: FontFamily = FontFamily.SansSerif

/** Крупная цена в карточке товара. */
val PriceStyle = TextStyle(
    fontFamily = DEFAULT_FONT_FAMILY,
    fontWeight = FontWeight.Bold,
    fontSize = 22.sp,
    lineHeight = 26.sp,
    letterSpacing = (-0.2).sp
)

val AppTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = DEFAULT_FONT_FAMILY,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = DEFAULT_FONT_FAMILY,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = DEFAULT_FONT_FAMILY,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = DEFAULT_FONT_FAMILY,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = DEFAULT_FONT_FAMILY,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = DEFAULT_FONT_FAMILY,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = DEFAULT_FONT_FAMILY,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = DEFAULT_FONT_FAMILY,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp
    ),
    bodySmall = TextStyle(
        fontFamily = DEFAULT_FONT_FAMILY,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = DEFAULT_FONT_FAMILY,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = DEFAULT_FONT_FAMILY,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = DEFAULT_FONT_FAMILY,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.3.sp
    )
)
