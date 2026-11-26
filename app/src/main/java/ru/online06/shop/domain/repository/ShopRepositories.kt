package ru.online06.shop.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.online06.shop.domain.model.CartItem
import ru.online06.shop.domain.model.Customer
import ru.online06.shop.domain.model.PreferredMessenger
import ru.online06.shop.domain.model.Product
import ru.online06.shop.domain.model.ThemeMode

/*
 * Вспомогательные репозитории магазина.
 * Все интерфейсы собраны в одном файле — они маленькие и всегда меняются вместе.
 */

/** Корзина (хранится в Room). */
interface CartRepository {

    /** Позиции корзины с подставленными товарами. */
    fun observeCart(): Flow<List<CartItem>>

    /** Общее количество единиц товара в корзине (для бейджа на иконке). */
    fun observeCount(): Flow<Int>

    /** Итоговая стоимость товаров в корзине, ₽. */
    fun observeItemsTotal(): Flow<Long>

    /** Добавляет товар; quantity — сколько штук добавить к имеющимся. */
    suspend fun add(productId: String, quantity: Int = 1)

    /** Задаёт точное количество; 0 — удаляет позицию. */
    suspend fun setQuantity(productId: String, quantity: Int)

    /** Удаляет позицию из корзины. */
    suspend fun remove(productId: String)

    /** Полностью очищает корзину. */
    suspend fun clear()
}

/** Избранное (хранится в Room, товары подтягиваются из каталога). */
interface FavoriteRepository {

    /** Товары, добавленные в избранное. */
    fun observeFavorites(): Flow<List<Product>>

    /** Множество id товаров в избранном — удобно для сердечек в списках. */
    fun observeFavoriteIds(): Flow<Set<String>>

    /** Добавляет/убирает товар из избранного. */
    suspend fun toggle(product: Product)

    /** Проверка, есть ли товар в избранном. */
    suspend fun isFavorite(productId: String): Boolean
}

/** Данные клиента (имя, телефон, адрес) — хранятся только на телефоне. */
interface CustomerRepository {

    /** Сохранённые данные клиента, если клиент их уже вводил. */
    fun observeCustomer(): Flow<Customer?>

    /** Сохраняет/обновляет данные клиента. */
    suspend fun save(customer: Customer)

    /** Удаляет данные клиента (кнопка «Стереть мои данные» в профиле). */
    suspend fun clear()
}

/** История поисковых запросов. */
interface SearchRepository {

    /** Последние запросы, новые сверху. */
    fun observeRecent(limit: Int = 8): Flow<List<String>>

    /** Сохраняет запрос (повторное слово поднимается вверх списка). */
    suspend fun add(query: String)

    /** Удаляет один запрос из истории. */
    suspend fun remove(query: String)

    /** Очищает историю поиска. */
    suspend fun clear()
}

/** Настройки приложения: тема и мессенджер по умолчанию (DataStore). */
interface SettingsRepository {

    fun observeThemeMode(): Flow<ThemeMode>

    suspend fun setThemeMode(mode: ThemeMode)

    fun observePreferredMessenger(): Flow<PreferredMessenger>

    suspend fun setPreferredMessenger(messenger: PreferredMessenger)
}
