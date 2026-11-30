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
     * Десять цифр номера без кода страны («9289300606»).
     *
     * Главное правило: если в тексте уже есть «+» (так выглядит поле после маски),
     * первая цифра — это код страны, и её отбрасываем. Иначе при вводе десятой цифры
     * в «+7 (928) 930-06-0» код страны принимался за часть номера и добавлялась лишняя «7».
     * Без «+» (вставка из буфера, ручной ввод) ведущие «7» или «8» отбрасываются,
     * только если цифр больше десяти или номер ещё неполный.
     */
    private fun national(raw: String): String {
        val only = raw.filter { it.isDigit() }
        if (only.isEmpty()) return ""
        val hasPlus = raw.trimStart().startsWith("+")
        val result = when {
            hasPlus -> only.drop(1)
            only.length >= 11 && (only.startsWith("7") || only.startsWith("8")) -> only.drop(1)
            only.length == 10 -> only
            only.length < 10 && (only.startsWith("7") || only.startsWith("8")) -> only.drop(1)
            else -> only
        }
        return result.take(10)
    }

    /**
     * Приводит ввод к формату 7XXXXXXXXXX:
     * «8 928 930 06 06» → «79289300606», «9289300606» → «79289300606»,
     * «+7 (928) 930-06-0» → «7928930060».
     */
    fun digits(raw: String): String {
        if (raw.none { it.isDigit() }) return ""
        return WHATSAPP_API_COUNTRY_CODE + national(raw)
    }

    /** Готовая маска по «сырому» вводу. Показывается в поле телефона. */
    fun format(raw: String): String {
        val digits = digits(raw)
        if (digits.isEmpty()) return ""

        val rest = digits.drop(1) // убираем «7», он уже в префиксе
        val builder = StringBuilder("+7")

        // Закрывающую скобку ставим, только когда есть следующие цифры: иначе её нельзя стереть
        // (поле тут же возвращало бы «)» обратно).
        if (rest.isNotEmpty()) builder.append(" (").append(rest.take(3))
        if (rest.length > 3) builder.append(")")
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

    // ------------------------------------------------------------------
    // Поле ввода: пользователь видит маску, а редактирует только 10 цифр номера.
    // ------------------------------------------------------------------

    /** 10 цифр номера без кода страны — именно они лежат в поле ввода. */
    fun nationalDigits(stored: String): String = national(stored)

    /**
     * Превращает то, что набрал пользователь в поле (только цифры номера), в сохраняемый текст
     * «+7 (928) 930-06-06». Вставка с «+7»/«8» в начале (11 цифр) тоже понимается; одиночные
     * «7» и «8» в начале считаются привычным кодом страны и не попадают в номер.
     */
    fun fromInput(typed: String): String {
        val cleaned = typed.filter { it.isDigit() }
        val nat = when {
            cleaned.length >= 11 && (cleaned.startsWith("7") || cleaned.startsWith("8")) -> cleaned.drop(1)
            cleaned == "7" || cleaned == "8" -> ""
            else -> cleaned
        }.take(10)
        return if (nat.isEmpty()) "" else format("+7$nat")
    }

    /** Маска для 10 цифр номера; пустая строка, пока цифр нет (тогда виден placeholder). */
    fun maskFor(national: String): String = if (national.isEmpty()) "" else format("+7$national")

    /** Где стоит курсор в маске, если слева от него [digitsBefore] цифр номера. */
    fun maskOffset(masked: String, digitsBefore: Int): Int {
        if (masked.isEmpty()) return 0
        if (digitsBefore <= 0) return (masked.indexOf('(') + 1).coerceAtLeast(0)
        var seen = -1 // первая цифра в маске — код страны, она не считается
        for (i in masked.indices) {
            if (masked[i].isDigit()) {
                seen++
                if (seen == digitsBefore) return i + 1
            }
        }
        return masked.length
    }

    /** Сколько цифр номера слева от позиции [offset] в маске. */
    fun digitsBeforeMaskOffset(masked: String, offset: Int): Int {
        if (masked.isEmpty()) return 0
        val head = masked.substring(0, offset.coerceIn(0, masked.length))
        return (head.count { it.isDigit() } - 1).coerceAtLeast(0)
    }
}
