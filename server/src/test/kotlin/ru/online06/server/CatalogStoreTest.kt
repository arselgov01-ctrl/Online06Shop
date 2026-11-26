package ru.online06.server

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Тесты на встроенной базе в памяти: ничего не устанавливается, файлы не создаются. */
class CatalogStoreTest {

    private var counter = 0

    private fun newStore(): CatalogStore {
        counter += 1
        val db = Database("jdbc:h2:mem:test${System.nanoTime()}_$counter;DB_CLOSE_DELAY=-1", "sa", "")
        db.createSchema()
        return CatalogStore(db)
    }

    private fun seed() = CatalogResponse(
        revision = 1,
        categories = listOf(
            CategoryDto("tools", "Инструмент", "Описание", 1),
            CategoryDto("home", "Дом", "", 2)
        ),
        products = listOf(
            ProductDto(
                id = "t01", name = "Шуруповёрт", category = "tools", price = 7990, oldPrice = 9490,
                description = "Описание", specs = mapOf("Напряжение" to "18 В"),
                images = listOf("https://example.com/1.jpg"), stock = 12, popular = true
            ),
            ProductDto(id = "h01", name = "Кастрюля", category = "home", price = 1500)
        )
    )

    @Test
    fun `пустая база заполняется начальным каталогом, повторный запуск ничего не дублирует`() {
        val store = newStore()
        store.seedIfEmpty(seed())
        store.seedIfEmpty(seed())

        val catalog = store.catalog()
        assertEquals(2, catalog.categories.size)
        assertEquals(2, catalog.products.size)
        assertEquals(1L, catalog.revision)
        assertEquals(mapOf("Напряжение" to "18 В"), store.product("t01")?.specs)
        assertNull(store.product("h01")?.oldPrice)
    }

    @Test
    fun `любое изменение увеличивает версию каталога`() {
        val store = newStore()
        store.seedIfEmpty(seed())

        store.saveProduct(ProductDto(id = "n01", name = "Новый", category = "home", price = 100), isNew = true)
        assertEquals(2L, store.revision())

        store.saveProduct(store.product("n01")!!.copy(price = 150), isNew = false)
        assertEquals(3L, store.revision())
        assertEquals(150L, store.product("n01")?.price)

        assertTrue(store.deleteProduct("n01"))
        assertEquals(4L, store.revision())
        assertNull(store.product("n01"))
    }

    @Test
    fun `категорию с товарами удалить нельзя, пустую можно`() {
        val store = newStore()
        store.seedIfEmpty(seed())

        assertEquals(DeleteCategoryResult.HAS_PRODUCTS, store.deleteCategory("tools"))
        store.saveCategory(CategoryDto("empty", "Пустая", "", 9), isNew = true)
        assertNotNull(store.category("empty"))
        assertEquals(DeleteCategoryResult.DELETED, store.deleteCategory("empty"))
        assertEquals(DeleteCategoryResult.NOT_FOUND, store.deleteCategory("empty"))
    }

    @Test
    fun `проверка формы товара находит ошибки`() {
        val known = setOf("tools")
        val bad = ProductForm(
            isNew = true, name = " ", category = "nope", price = "-5", oldPrice = "abc", stock = "x",
            specs = "без двоеточия", images = "javascript:alert(1)"
        )
        val result = Validation.toDto(bad, known)
        assertNull(result.value)
        assertTrue(result.errors.size >= 6, "ожидали много ошибок, получили: ${result.errors}")
    }

    @Test
    fun `корректная форма товара превращается в товар`() {
        val form = ProductForm(
            isNew = true, name = " Дрель ", category = "tools", price = "5000", oldPrice = "6000", stock = "3",
            popular = true, description = "Мощная", specs = "Мощность: 800 Вт\nВес: 2 кг",
            images = "https://example.com/a.jpg\nhttps://example.com/b.jpg"
        )
        val dto = Validation.toDto(form, setOf("tools")).value
        assertNotNull(dto)
        assertEquals("Дрель", dto.name)
        assertEquals(5000L, dto.price)
        assertEquals(6000L, dto.oldPrice)
        assertEquals(listOf("Мощность", "Вес"), dto.specs.keys.toList())
        assertEquals(2, dto.images.size)
    }

    @Test
    fun `цена форматируется с пробелами`() {
        assertEquals("12 990 ₽", formatRubles(12990))
        assertEquals("500 ₽", formatRubles(500))
    }
}
