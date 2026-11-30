package ru.online06.shop.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Юнит-тесты форматирования цен и телефонной маски.
 * Это чистые функции, поэтому проверяются обычным JUnit без эмулятора.
 */
class FormatTest {

    // --- Цена ------------------------------------------------------------

    @Test
    fun `цена форматируется с пробелом и символом рубля`() {
        assertEquals("12 990 ₽", 12990L.toPrice())
    }

    @Test
    fun `цена без тысяч не содержит пробела`() {
        assertEquals("990 ₽", 990L.toPrice())
    }

    @Test
    fun `нулевая цена`() {
        assertEquals("0 ₽", 0L.toPrice())
    }

    @Test
    fun `большая сумма`() {
        assertEquals("1 299 990 ₽", 1299990L.toPrice())
    }

    @Test
    fun `число без валюты`() {
        assertEquals("5 000", 5000L.toNumber())
    }

    // --- Дата ------------------------------------------------------------

    @Test
    fun `короткая дата содержит только цифры и точки`() {
        val formatted = 1_760_000_000_000L.toShortDate()
        assertTrue("Формат ДД.ММ.ГГГГ", Regex("""\d{2}\.\d{2}\.\d{4}""").matches(formatted))
    }

    // --- Телефон ----------------------------------------------------------

    @Test
    fun `маска подставляется по цифрам`() {
        assertEquals("+7 (928) 930-06-06", PhoneMask.format("9289300606"))
    }

    @Test
    fun `восьмёрка в начале превращается в семь`() {
        assertEquals("+7 (928) 930-06-06", PhoneMask.format("89289300606"))
    }

    @Test
    fun `набор цифр по одной не добавляет лишнюю семёрку`() {
        var field = ""
        for (digit in "9626457474") {
            field = PhoneMask.format(field + digit)
        }
        assertEquals("+7 (962) 645-74-74", field)
        assertEquals("+79626457474", PhoneMask.normalize(field))
        assertTrue(PhoneMask.isValid(field))
    }

    @Test
    fun `первая цифра не теряется`() {
        assertEquals("+7 (9", PhoneMask.format("9"))
    }

    @Test
    fun `номер на семёрку после кода страны не дублируется`() {
        var field = ""
        for (digit in "77726499906") {
            field = PhoneMask.format(field + digit)
        }
        assertEquals("+7 (772) 649-99-06", field)
    }

    @Test
    fun `повторное форматирование не меняет результат`() {
        val once = PhoneMask.format("+7 (962) 645-74-74")
        assertEquals("+7 (962) 645-74-74", once)
        assertEquals(once, PhoneMask.format(once))
        assertEquals("+7 (962", PhoneMask.format("+7 (962"))
    }

    @Test
    fun `номер из буфера с плюсом и без`() {
        assertEquals("+7 (962) 645-74-74", PhoneMask.format("+79626457474"))
        assertEquals("+7 (962) 645-74-74", PhoneMask.format("89626457474"))
        assertEquals("+7 (962) 645-74-74", PhoneMask.format("9626457474"))
    }

    @Test
    fun `поле с десятью цифрами собирает номер по порядку`() {
        var stored = ""
        for (digit in "9626457474") {
            stored = PhoneMask.fromInput(PhoneMask.nationalDigits(stored) + digit)
        }
        assertEquals("+7 (962) 645-74-74", stored)
        assertEquals("9626457474", PhoneMask.nationalDigits(stored))
    }

    @Test
    fun `вставка цифры в середину не ломает номер`() {
        val inserted = PhoneMask.nationalDigits("+7 (962) 645").let { it.substring(0, 3) + "7" + it.substring(3) }
        assertEquals("9627645", inserted)
        assertEquals("+7 (962) 764-5", PhoneMask.fromInput(inserted))
    }

    @Test
    fun `курсор в маске соответствует цифрам`() {
        val masked = PhoneMask.maskFor("9626457474")
        for (count in 0..10) {
            assertEquals(count, PhoneMask.digitsBeforeMaskOffset(masked, PhoneMask.maskOffset(masked, count)))
        }
        assertEquals(masked.length, PhoneMask.maskOffset(masked, 10))
        assertEquals("", PhoneMask.maskFor(""))
    }

    @Test
    fun `одиночные семёрка и восьмёрка в начале не попадают в номер`() {
        assertEquals("", PhoneMask.fromInput("7"))
        assertEquals("", PhoneMask.fromInput("8"))
        assertEquals("+7 (962) 645-74-74", PhoneMask.fromInput("89626457474"))
    }

    @Test
    fun `пустой ввод даёт пустую маску`() {
        assertEquals("", PhoneMask.format(""))
    }

    @Test
    fun `номер валиден при 11 цифрах`() {
        assertTrue(PhoneMask.isValid("+7 (928) 930-06-06"))
        assertTrue(PhoneMask.isValid("89289300606"))
        assertFalse(PhoneMask.isValid("+7 (928) 930-06"))
        assertFalse(PhoneMask.isValid(""))
    }

    @Test
    fun `нормализация оставляет плюс и цифры`() {
        assertEquals("+79289300606", PhoneMask.normalize("89289300606"))
    }

    @Test
    fun `для WhatsApp нужен номер без плюса`() {
        assertEquals("79289300606", PhoneMask.forWhatsApp("+7 (928) 930-06-06"))
    }
}
