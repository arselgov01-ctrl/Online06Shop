package ru.online06.shop.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.online06.shop.domain.model.Category

/** Доступ к категориям каталога (в будущем — GET /api/categories). */
interface CategoryRepository {

    /** Список категорий с количеством товаров. */
    fun observeAll(): Flow<List<Category>>

    /** Категория по slug. */
    suspend fun getBySlug(slug: String): Category?
}
