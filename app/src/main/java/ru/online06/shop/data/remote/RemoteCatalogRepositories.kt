package ru.online06.shop.data.remote

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import ru.online06.shop.di.IoDispatcher
import ru.online06.shop.domain.model.Category
import ru.online06.shop.domain.model.Product
import ru.online06.shop.domain.repository.CategoryRepository
import ru.online06.shop.domain.repository.ProductRepository
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * СЕРВЕРНАЯ реализация ProductRepository (Retrofit).
 *
 * Пока НЕ подключена: в di/DataModule.kt активна LocalProductRepository.
 * Как включить — см. docs/BACKEND_MIGRATION.md (3 строки кода).
 *
 * Поведение:
 *  - каталог читается один раз и кешируется в памяти;
 *  - при отсутствии сети кеш остаётся доступным (последний загруженный каталог);
 *  - ошибки сети отдаются наружу как IOException — экран покажет
 *    состояние ошибки с кнопкой «Повторить».
 */
@Singleton
class RemoteProductRepository @Inject constructor(
    private val api: ShopApi,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ProductRepository {

    private val mutex = Mutex()
    private var cache: List<Product> = emptyList()
    private var revision: Long = 0

    private suspend fun load(): List<Product> {
        if (cache.isNotEmpty()) return cache
        return mutex.withLock {
            if (cache.isNotEmpty()) {
                cache
            } else {
                withContext(ioDispatcher) {
                    val response = api.getCatalog(revision)
                    cache = response.products.map { it.toDomain() }
                    revision = response.revision
                    cache
                }
            }
        }
    }

    override fun observeAll(): Flow<List<Product>> = flow { emit(load()) }.flowOn(ioDispatcher)

    override fun observePopular(limit: Int): Flow<List<Product>> = flow {
        emit(load().filter { it.isPopular && it.canBeOrdered }.take(limit))
    }.flowOn(ioDispatcher)

    override fun observeByCategory(slug: String): Flow<List<Product>> = flow {
        emit(load().filter { it.categorySlug == slug })
    }.flowOn(ioDispatcher)

    override fun search(query: String): Flow<List<Product>> = flow {
        val normalized = query.trim().lowercase()
        emit(
            if (normalized.isEmpty()) {
                emptyList()
            } else {
                load().filter { product ->
                    product.name.lowercase().contains(normalized) ||
                        product.description.lowercase().contains(normalized) ||
                        product.specs.any { it.value.lowercase().contains(normalized) }
                }
            }
        )
    }.flowOn(ioDispatcher)

    override suspend fun getById(id: String): Product? = load().firstOrNull { it.id == id }

    override suspend fun getByIds(ids: List<String>): List<Product> {
        val wanted = ids.toSet()
        return load().filter { it.id in wanted }
    }

    /** Сбрасывает кеш и принудительно читает каталог с сервера. */
    override suspend fun refresh() {
        mutex.withLock {
            cache = emptyList()
        }
    }
}

/** СЕРВЕРНАЯ реализация CategoryRepository (Retrofit). */
@Singleton
class RemoteCategoryRepository @Inject constructor(
    private val api: ShopApi,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : CategoryRepository {

    private val mutex = Mutex()
    private var cache: List<Category> = emptyList()

    private suspend fun load(): List<Category> {
        if (cache.isNotEmpty()) return cache
        return mutex.withLock {
            if (cache.isNotEmpty()) {
                cache
            } else {
                withContext(ioDispatcher) {
                    val response = api.getCatalog()
                    // Сервер не присылает счётчики: считаем товары в наличии по категориям сами.
                    val counts = response.products.filter { it.stock > 0 }.groupingBy { it.category }.eachCount()
                    cache = response.categories
                        .map { it.toDomain().copy(productCount = counts[it.slug] ?: 0) }
                        .sortedBy { it.sortOrder }
                    cache
                }
            }
        }
    }

    override fun observeAll(): Flow<List<Category>> = flow { emit(load()) }.flowOn(ioDispatcher)

    override suspend fun getBySlug(slug: String): Category? = load().firstOrNull { it.slug == slug }
}
