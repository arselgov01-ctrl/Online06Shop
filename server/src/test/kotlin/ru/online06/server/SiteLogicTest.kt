package ru.online06.server

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SiteLogicTest {
    private fun p(id: String, price: Long, popular: Boolean = false, name: String = id, cat: String = "tools", desc: String = "") =
        ProductDto(id = id, name = name, category = cat, price = price, popular = popular, description = desc)

    @Test fun discount() {
        assertEquals(15, discountPercent(7990, 9490))
        assertNull(discountPercent(100, null))
        assertNull(discountPercent(100, 100))
        assertNull(discountPercent(100, 50))
    }

    @Test fun availabilityThresholds() {
        assertEquals(Availability.OUT, availability(0))
        assertEquals(Availability.LOW, availability(3))
        assertEquals(Availability.IN_STOCK, availability(4))
        assertEquals("Осталось мало: 2 шт.", availabilityText(2))
    }

    @Test fun sorting() {
        val list = listOf(p("a", 300), p("b", 100, popular = true), p("c", 200, popular = true))
        assertEquals(listOf("b", "c", "a"), sortProducts(list, Sort.POPULAR).map { it.id })
        assertEquals(listOf("b", "c", "a"), sortProducts(list, Sort.CHEAP).map { it.id })
        assertEquals(listOf("a", "c", "b"), sortProducts(list, Sort.EXPENSIVE).map { it.id })
        assertEquals(Sort.POPULAR, Sort.from("мусор"))
    }

    @Test fun search() {
        val cats = listOf(CategoryDto("tools", "Инструмент"))
        val list = listOf(p("1", 1, name = "Шуруповёрт МастерПро"), p("2", 1, name = "Велосипед", desc = "для города"))
        assertEquals(listOf("1"), searchProducts(list, cats, "ШУРУПОВЁРТ").map { it.id })
        assertEquals(listOf("2"), searchProducts(list, cats, "велосипед города").map { it.id })
        assertEquals(2, searchProducts(list, cats, "инструмент").size)
        assertEquals(0, searchProducts(list, cats, "   ").size)
    }

    @Test fun plurals() {
        assertEquals("1 товар", pluralProducts(1))
        assertEquals("3 товара", pluralProducts(3))
        assertEquals("5 товаров", pluralProducts(5))
        assertEquals("11 товаров", pluralProducts(11))
        assertEquals("21 товар", pluralProducts(21))
        assertEquals("112 товаров", pluralProducts(112))
    }
}
