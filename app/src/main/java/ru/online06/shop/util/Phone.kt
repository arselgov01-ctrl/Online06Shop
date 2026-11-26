package ru.online06.shop.util

/*
 * Телефонная маска «+7 (928) 930-06-06».
 *
 * Правило одно: пользователь вводит только цифры, маска подставляется сама.
 * В заказ и в текст менеджеру уходит нормализованный номер из digits().
 */
object PhoneMask {

    /** Телефон менеджера WhatsApp, очищенный от нецифровых символов (для https://wa.me/). */
    const val WHATSAPP_API_COUNTRY_CODE = "7"

    /**
     * Оставляет только цифры и приводит к формату 7XXXXXXXXXX:
     * «8 928 930 06 06» → «79289300606», «9289300606» → «79289300606».
     */
    fun digits(raw: String): String {
        val only = raw.filter { it.isDigit() }
        return when {
            only.isEmpty() -> ""
            // Пользователь начал с «8» (как пишут по привычке) — подставляем «7» сразу.
            only == "8" -> WHATSAPP_API_COUNTRY_CODE
            only.length == 10 -> WHATSAPP_API_COUNTRY_CODE + only
            only.length == 11 && only.startsWith("8") -> WHATSAPP_API_COUNTRY_CODE + only.drop(1)
            else -> only
        }
    }

    /** Готовая маска по «сырому» вводу. Показывается в поле телефона. */
    fun format(raw: String): String {
        val digits = digits(raw)
        if (digits.isEmpty()) return ""

        val rest = digits.drop(1) // убираем «7», он уже в префиксе
        val builder = StringBuilder("+7")

        if (rest.isNotEmpty()) builder.append(" (").append(rest.take(3))
        if (rest.length >= 3) builder.append(")")
        if (rest.length > 3) builder.append(" ").append(rest.drop(3).take(3))
        if (rest.length > 6) builder.append("-").append(rest.drop(6).take(2))
        if (rest.length > 8) builder.append("-").append(rest.drop(8).take(2))

        return builder.toString()
    }

    /** Валидный российский номер: 11 цифр и начинается с 7. */
    fun isValid(raw: String): Boolean {
        val digits = digits(raw)
        return digits.length == 11 && digits.startsWith(WHATSAPP_API_COUNTRY_CODE)
    }

    /** Номер для отправки в мессенджер: «+79289300606». */
    fun normalize(raw: String): String {
        val digits = digits(raw)
        return if (digits.isEmpty()) "" else "+$digits"
    }

    /** Номер без знаков — для ссылки wa.me. */
    fun forWhatsApp(raw: String): String = digits(raw)
}
