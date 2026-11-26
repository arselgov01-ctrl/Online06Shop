package ru.online06.shop.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/*
 * ЕДИНСТВЕННОЕ место с цветами приложения.
 * Хотите перекрасить магазин — меняйте значения здесь, остальные файлы трогать не нужно.
 *
 * Бренд: насыщенный зелёный (основной) + яркий пурпурный/фуксия (цены, скидки, «В корзину»).
 */

// --- Основной зелёный (светлая тема) --------------------------------------
val BrandGreen = Color(0xFF0E8A3E)
val BrandGreenPressed = Color(0xFF0B6E31)
val BrandGreenContainer = Color(0xFFC6F1D3)
val OnBrandGreenContainer = Color(0xFF0A3D1C)

// --- Акцент фуксия (светлая тема) ----------------------------------------
val BrandFuchsia = Color(0xFFE0119B)
val BrandFuchsiaPressed = Color(0xFFB60080)
val BrandFuchsiaContainer = Color(0xFFFFD7EE)
val OnBrandFuchsiaContainer = Color(0xFF4A0033)

// --- Светлая тема: поверхности и текст -----------------------------------
val LightBackground = Color(0xFFF6F7F9)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFECEFF2)
val LightOutline = Color(0xFFC6CBD3)
val LightOnSurface = Color(0xFF16181C)
val LightOnSurfaceVariant = Color(0xFF6A7078)
val LightError = Color(0xFFC4281C)

// --- Тёмная тема ----------------------------------------------------------
val DarkBackground = Color(0xFF121417)
val DarkSurface = Color(0xFF1A1D21)
val DarkSurfaceVariant = Color(0xFF23272C)
val DarkOutline = Color(0xFF3A4048)
val DarkOnSurface = Color(0xFFF2F4F6)
val DarkOnSurfaceVariant = Color(0xFFA2A9B2)
val DarkGreen = Color(0xFF3FCE82)
val DarkGreenContainer = Color(0xFF0F4F2A)
val DarkFuchsia = Color(0xFFF65BC6)
val DarkFuchsiaContainer = Color(0xFF57133F)
val DarkError = Color(0xFFFF8A80)

// --- Дополнительные семантические цвета ----------------------------------
val StockInStock = Color(0xFF0E8A3E)
val StockLow = Color(0xFFE07A11)
val StockOut = Color(0xFFD32F2F)
val RatingStar = Color(0xFFF5A623)
val BadgeBackground = Color(0xFFE0119B)
val ChipBackground = Color(0xFFEFF2F5)

/**
 * Цвета, которых нет в стандартной схеме Material 3.
 * Доступны из любого композабла через `MaterialTheme.extended.*`.
 */
@Immutable
data class ExtendedColors(
    val price: Color,           // акцентная цена
    val oldPrice: Color,        // зачёркнутая старая цена
    val discountBadge: Color,   // бейдж со скидкой
    val inStock: Color,         // «в наличии»
    val lowStock: Color,        // «осталось мало»
    val outOfStock: Color,      // «нет в наличии»
    val star: Color,            // рейтинг/иконки оценок
    val bannerOverlay: Color    // затемнение поверх баннера
)

val LightExtendedColors = ExtendedColors(
    price = BrandFuchsia,
    oldPrice = LightOnSurfaceVariant,
    discountBadge = BrandFuchsia,
    inStock = StockInStock,
    lowStock = StockLow,
    outOfStock = StockOut,
    star = RatingStar,
    bannerOverlay = Color(0x66000000)
)

val DarkExtendedColors = ExtendedColors(
    price = DarkFuchsia,
    oldPrice = DarkOnSurfaceVariant,
    discountBadge = DarkFuchsia,
    inStock = DarkGreen,
    lowStock = Color(0xFFFFB74D),
    outOfStock = DarkError,
    star = RatingStar,
    bannerOverlay = Color(0x99000000)
)
