package ru.online06.shop.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.online06.shop.domain.model.Product

/**
 * Доступ к товарам.
 *
 * ЭКРАНЫ ЗНАЮТ ТОЛЬКО ЭТОТ ИНТЕРФЕЙС.
 * Сегодня за ним стоит LocalProductRepository (assets/products.json),
 * завтра — RemoteProductRepository (REST API). Экраны и ViewModel не меняются.
 */
interface ProductRepository {

    /** Все товары каталога. */
    fun observeAll(): Flow<List<Product>>

    /** Популярные товары (для главной). */
    fun observePopular(limit: Int = 8): Flow<List<Product>>

    /** Товары конкретной категории. */
    fun observeByCategory(slug: String): Flow<List<Product>>

    /** Поиск по названию и описанию. Пустой запрос → пустой список. */
    fun search(query: String): Flow<List<Product>>

    /**
     * Принудительно перечитывает данные из источника.
     * Вызывается кнопкой «Повторить» на экране ошибки.
     */
    suspend fun refresh()

    /** Один товар по идентификатору. */
    suspend fun getById(id: String): Product?

    /** Товары по списку идентификаторов (для избранного и повтора заказа). */
    suspend fun getByIds(ids: List<String>): List<Product>
}
