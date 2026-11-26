package ru.online06.server

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import java.sql.Connection
import java.sql.ResultSet
import java.sql.Types

/** Результат удаления категории. */
enum class DeleteCategoryResult { DELETED, NOT_FOUND, HAS_PRODUCTS }

/**
 * Всё, что сервер умеет делать с каталогом: читать, добавлять, менять, удалять.
 * Каждое изменение увеличивает revision — по нему приложение и сайт поймут, что каталог обновился.
 */
class CatalogStore(private val db: Database) {

    // ------------------------------------------------------------------ чтение

    fun revision(): Long = db.tx { readRevision(it) }

    fun catalog(): CatalogResponse = db.tx { c ->
        CatalogResponse(
            revision = readRevision(c),
            categories = readCategories(c),
            products = readProducts(c)
        )
    }

    fun listCategories(): List<CategoryDto> = db.tx { readCategories(it) }

    fun listProducts(): List<ProductDto> = db.tx { readProducts(it) }

    fun product(id: String): ProductDto? = listProducts().firstOrNull { it.id == id }

    fun category(slug: String): CategoryDto? = listCategories().firstOrNull { it.slug == slug }

    // ------------------------------------------------------------------ товары

    /** isNew = true — вставить новый товар, иначе обновить существующий (по id). */
    fun saveProduct(product: ProductDto, isNew: Boolean) {
        db.tx { c ->
            if (isNew) insertProduct(c, product, System.currentTimeMillis()) else updateProduct(c, product)
            bumpRevision(c)
        }
    }

    fun deleteProduct(id: String): Boolean = db.tx { c ->
        val deleted = c.prepareStatement("DELETE FROM products WHERE id = ?").use { st ->
            st.setString(1, id)
            st.executeUpdate()
        }
        if (deleted > 0) bumpRevision(c)
        deleted > 0
    }

    // ------------------------------------------------------------------ категории

    fun saveCategory(category: CategoryDto, isNew: Boolean) {
        db.tx { c ->
            if (isNew) {
                c.prepareStatement(
                    "INSERT INTO categories (slug, title, short_description, sort_order) VALUES (?, ?, ?, ?)"
                ).use { st ->
                    st.setString(1, category.slug)
                    st.setString(2, category.title)
                    st.setString(3, category.shortDescription)
                    st.setInt(4, category.sortOrder)
                    st.executeUpdate()
                }
            } else {
                c.prepareStatement(
                    "UPDATE categories SET title = ?, short_description = ?, sort_order = ? WHERE slug = ?"
                ).use { st ->
                    st.setString(1, category.title)
                    st.setString(2, category.shortDescription)
                    st.setInt(3, category.sortOrder)
                    st.setString(4, category.slug)
                    st.executeUpdate()
                }
            }
            bumpRevision(c)
        }
    }

    /** Категорию с товарами удалить нельзя: сначала нужно перенести или удалить товары. */
    fun deleteCategory(slug: String): DeleteCategoryResult = db.tx { c ->
        val productCount = c.prepareStatement("SELECT COUNT(*) FROM products WHERE category = ?").use { st ->
            st.setString(1, slug)
            st.executeQuery().use { rs -> if (rs.next()) rs.getInt(1) else 0 }
        }
        if (productCount > 0) {
            DeleteCategoryResult.HAS_PRODUCTS
        } else {
            val deleted = c.prepareStatement("DELETE FROM categories WHERE slug = ?").use { st ->
                st.setString(1, slug)
                st.executeUpdate()
            }
            if (deleted > 0) {
                bumpRevision(c)
                DeleteCategoryResult.DELETED
            } else {
                DeleteCategoryResult.NOT_FOUND
            }
        }
    }

    // ------------------------------------------------------------------ начальные данные

    /** Заполняет пустую базу товарами из seed/catalog.json. Непустую базу не трогает. */
    fun seedIfEmpty(seed: CatalogResponse) {
        db.tx { c ->
            val categoriesCount = countRows(c, "categories")
            val productsCount = countRows(c, "products")
            if (categoriesCount == 0 && productsCount == 0) {
                for (category in seed.categories) {
                    c.prepareStatement(
                        "INSERT INTO categories (slug, title, short_description, sort_order) VALUES (?, ?, ?, ?)"
                    ).use { st ->
                        st.setString(1, category.slug)
                        st.setString(2, category.title)
                        st.setString(3, category.shortDescription)
                        st.setInt(4, category.sortOrder)
                        st.executeUpdate()
                    }
                }
                val base = System.currentTimeMillis()
                seed.products.forEachIndexed { index, product ->
                    insertProduct(c, product, base + index)
                }
            }
            // Версия каталога всегда >= 1 (0 приложение использует как «ещё ничего не загружено»).
            if (readRevision(c) == 0L) {
                c.prepareStatement("DELETE FROM meta WHERE meta_key = 'revision'").use { it.executeUpdate() }
                c.prepareStatement("INSERT INTO meta (meta_key, meta_value) VALUES ('revision', ?)").use { st ->
                    st.setLong(1, maxOf(seed.revision, 1L))
                    st.executeUpdate()
                }
            }
        }
    }

    // ------------------------------------------------------------------ внутренние функции

    private fun countRows(c: Connection, table: String): Int =
        c.prepareStatement("SELECT COUNT(*) FROM $table").use { st ->
            st.executeQuery().use { rs -> if (rs.next()) rs.getInt(1) else 0 }
        }

    private fun readRevision(c: Connection): Long =
        c.prepareStatement("SELECT meta_value FROM meta WHERE meta_key = 'revision'").use { st ->
            st.executeQuery().use { rs -> if (rs.next()) rs.getLong(1) else 0L }
        }

    private fun bumpRevision(c: Connection) {
        val updated = c.prepareStatement(
            "UPDATE meta SET meta_value = meta_value + 1 WHERE meta_key = 'revision'"
        ).use { it.executeUpdate() }
        if (updated == 0) {
            c.prepareStatement("INSERT INTO meta (meta_key, meta_value) VALUES ('revision', 1)").use { it.executeUpdate() }
        }
    }

    private fun readCategories(c: Connection): List<CategoryDto> =
        c.prepareStatement(
            "SELECT slug, title, short_description, sort_order FROM categories ORDER BY sort_order, slug"
        ).use { st ->
            st.executeQuery().use { rs ->
                val result = ArrayList<CategoryDto>()
                while (rs.next()) {
                    result.add(
                        CategoryDto(
                            slug = rs.getString("slug"),
                            title = rs.getString("title"),
                            shortDescription = rs.getString("short_description"),
                            sortOrder = rs.getInt("sort_order")
                        )
                    )
                }
                result
            }
        }

    private fun readProducts(c: Connection): List<ProductDto> =
        c.prepareStatement(
            "SELECT id, name, category, price, old_price, description, specs_json, images_json, stock, popular " +
                "FROM products ORDER BY created_at, id"
        ).use { st ->
            st.executeQuery().use { rs ->
                val result = ArrayList<ProductDto>()
                while (rs.next()) result.add(rs.toProduct())
                result
            }
        }

    private fun ResultSet.toProduct(): ProductDto {
        val oldPriceValue = getLong("old_price")
        val oldPriceIsNull = wasNull()
        return ProductDto(
            id = getString("id"),
            name = getString("name"),
            category = getString("category"),
            price = getLong("price"),
            oldPrice = if (oldPriceIsNull) null else oldPriceValue,
            description = getString("description"),
            specs = AppJson.decodeFromString(SPECS_SERIALIZER, getString("specs_json")),
            images = AppJson.decodeFromString(IMAGES_SERIALIZER, getString("images_json")),
            stock = getInt("stock"),
            popular = getBoolean("popular")
        )
    }

    private fun insertProduct(c: Connection, p: ProductDto, createdAt: Long) {
        c.prepareStatement(
            "INSERT INTO products (id, name, category, price, old_price, description, specs_json, " +
                "images_json, stock, popular, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
        ).use { st ->
            st.setString(1, p.id)
            st.setString(2, p.name)
            st.setString(3, p.category)
            st.setLong(4, p.price)
            val oldPrice = p.oldPrice
            if (oldPrice == null) st.setNull(5, Types.BIGINT) else st.setLong(5, oldPrice)
            st.setString(6, p.description)
            st.setString(7, AppJson.encodeToString(SPECS_SERIALIZER, p.specs))
            st.setString(8, AppJson.encodeToString(IMAGES_SERIALIZER, p.images))
            st.setInt(9, p.stock)
            st.setBoolean(10, p.popular)
            st.setLong(11, createdAt)
            st.executeUpdate()
        }
    }

    private fun updateProduct(c: Connection, p: ProductDto) {
        c.prepareStatement(
            "UPDATE products SET name = ?, category = ?, price = ?, old_price = ?, description = ?, " +
                "specs_json = ?, images_json = ?, stock = ?, popular = ? WHERE id = ?"
        ).use { st ->
            st.setString(1, p.name)
            st.setString(2, p.category)
            st.setLong(3, p.price)
            val oldPrice = p.oldPrice
            if (oldPrice == null) st.setNull(4, Types.BIGINT) else st.setLong(4, oldPrice)
            st.setString(5, p.description)
            st.setString(6, AppJson.encodeToString(SPECS_SERIALIZER, p.specs))
            st.setString(7, AppJson.encodeToString(IMAGES_SERIALIZER, p.images))
            st.setInt(8, p.stock)
            st.setBoolean(9, p.popular)
            st.setString(10, p.id)
            st.executeUpdate()
        }
    }

    private companion object {
        val SPECS_SERIALIZER = MapSerializer(String.serializer(), String.serializer())
        val IMAGES_SERIALIZER = ListSerializer(String.serializer())
    }
}
