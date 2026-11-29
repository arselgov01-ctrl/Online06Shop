package ru.online06.server

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ContactsTest {
    @Test fun emptyEnvHidesEverything() {
        val c = Contacts(emptyMap())
        assertNull(c.phone); assertNull(c.whatsappDigits); assertNull(c.telegramUser); assertNull(c.maxUrl); assertNull(c.email)
        assertFalse(c.hasAnyContact)
    }

    @Test fun phoneFormats() {
        assertEquals("+79626457474", Contacts.normalizePhone("+7 962 645-74-74"))
        assertEquals("+79626457474", Contacts.normalizePhone("8 (962) 645 74 74"))
        assertEquals("+79626457474", Contacts.normalizePhone("9626457474"))
        assertNull(Contacts.normalizePhone("12345"))
        assertEquals("+7 (962) 645-74-74", Contacts.formatPhone("+79626457474"))
    }

    @Test fun parsesValues() {
        val c = Contacts(mapOf(
            "SHOP_PHONE" to "+79626457474", "SHOP_WHATSAPP" to "89626457474", "SHOP_TELEGRAM" to "@shop_manager",
            "SHOP_MAX" to "https://max.ru/shop", "SHOP_EMAIL" to "info@example.ru", "SHOP_ADDRESS" to "  Магас  "
        ))
        assertEquals("tel:+79626457474", c.phoneLink)
        assertEquals("79626457474", c.whatsappDigits)
        assertEquals("shop_manager", c.telegramUser)
        assertEquals("Магас", c.address)
        assertTrue(c.hasMessengers && c.hasAnyContact)
    }

    @Test fun rejectsBadValues() {
        val c = Contacts(mapOf("SHOP_TELEGRAM" to "a b", "SHOP_MAX" to "http://x", "SHOP_EMAIL" to "not-an-email", "SHOP_PHONE" to "abc"))
        assertNull(c.telegramUser); assertNull(c.maxUrl); assertNull(c.email); assertNull(c.phone)
    }
}
