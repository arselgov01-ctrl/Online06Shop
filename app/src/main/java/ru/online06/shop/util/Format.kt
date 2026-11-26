package ru.online06.shop.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/*
 * Форматирование цен и дат.
 * Все деньги в приложении — целые рубли, поэтому формат прост и не зависит
 * от настроек устройства.
 */

/** Символы группировки: неразрывный пробел → «12 990 ₽». */
private val priceSymbols: DecimalFormatSymbols = DecimalFormatSymbols(Locale("ru")).apply {
    groupingSeparator = ' '
    decimalSeparator = ','
}

// Канонический шаблон разделителя тысяч: работает для любой величины суммы.
private val priceFormat = DecimalFormat("#,##0", priceSymbols).also {
    it.isGroupingUsed = true
}

/** «12 990 ₽» — основной формат цен. */
fun Long.toPrice(): String = "${priceFormat.format(this)} ₽"

/** Число без валюты: «12 990». */
fun Long.toNumber(): String = priceFormat.format(this)

/** Диапазон цен для фильтра: «от 1 000 ₽». */
fun Long.toPriceFrom(): String = "от ${toPrice()}"

/**
 * Дата заказа: «14 марта 2026, 18:42».
 * java.time на API 24 без desugaring недоступен, поэтому SimpleDateFormat.
 */
fun Long.toOrderDate(): String {
    val format = SimpleDateFormat("d MMMM yyyy, HH:mm", Locale("ru"))
    return format.format(Date(this))
}

/** Короткая дата для карточек истории: «14.03.2026». */
fun Long.toShortDate(): String {
    val format = SimpleDateFormat("dd.MM.yyyy", Locale("ru"))
    return format.format(Date(this))
}

/** Одиночная цена в карточке товара. */
fun Long.toOrderItemPrice(): String = toPrice()
