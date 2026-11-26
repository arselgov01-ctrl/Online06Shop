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
