package ru.online06.shop.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/*
 * Формы (закругления) в одном месте.
 * Стиль «как у маркетплейсов»: у карточек заметное закругление, у кнопок — мягкое.
 */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/* Отдельные часто используемые формы — чтобы не плодить магические числа. */
val ProductCardShape = RoundedCornerShape(16.dp)
val SearchFieldShape = RoundedCornerShape(14.dp)
val BannerShape = RoundedCornerShape(20.dp)
val BadgeShape = RoundedCornerShape(8.dp)
val BottomSheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
