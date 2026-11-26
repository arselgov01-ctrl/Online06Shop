package ru.online06.shop.data.assets

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import ru.online06.shop.di.IoDispatcher
import ru.online06.shop.domain.model.Category
import ru.online06.shop.domain.model.Product
import ru.online06.shop.domain.repository.CategoryRepository
import ru.online06.shop.domain.repository.ProductRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * ЛОКАЛЬНАЯ реализация ProductRepository: читает assets/products.json.
 *
 * Каталог грузится один раз и кешируется в памяти (30–1000 позиций читаются мгновенно),
 * поэтому повторные запросы экранов не приводят к повторному чтению файла.
 */
@Singleton
class LocalProductRepository @Inject constructor(
    private val dataSource: ProductsJsonDataSource,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ProductRepository {

    private val mutex = Mutex()

    /** null — ещё не загружено; загрузка выполняется один раз. */
    private var loaded: List<Product>? = null

    private suspend fun load(): List<Product> {
        loaded?.let { return it }
        return mutex.withLock {
            loaded ?: withContext(ioDispatcher) {
                val products = dataSource.loadProducts()
                loaded = products
                products
            }
        }
    }

    /**
     * Сбрасывает кеш: следующее обращение к каталогу снова читает products.json.
     * Нужен кнопке «Повторить» и для будущей серверной реализации.
     */
    override suspend fun refresh() {
        mutex.withLock { loaded = null }
    }

    override fun observeAll(): Flow<List<Product>> = flow { emit(load()) }

    override fun observePopular(limit: Int): Flow<List<Product>> = flow {
        emit(load().filter { it.isPopular && it.canBeOrdered }.take(limit))
    }

    override fun observeByCategory(slug: String): Flow<List<Product>> = flow {
        emit(load().filter { it.categorySlug == slug })
    }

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
    }

    override suspend fun getById(id: String): Product? = load().firstOrNull { it.id == id }

    override suspend fun getByIds(ids: List<String>): List<Product> {
        val wanted = ids.toSet()
        return load().filter { it.id in wanted }
    }
}

/** ЛОКАЛЬНАЯ реализация CategoryRepository: справочник категорий + счётчики товаров. */
@Singleton
class LocalCategoryRepository @Inject constructor(
    private val productRepository: ProductRepository
) : CategoryRepository {

    override fun observeAll(): Flow<List<Category>> =
        productRepository.observeAll().map { products ->
            val counts = products.groupingBy { it.categorySlug }.eachCount()
            LocalCategories.all
                .filter { category -> counts.containsKey(category.slug) }
                .map { category -> category.copy(productCount = counts[category.slug] ?: 0) }
        }

    override suspend fun getBySlug(slug: String): Category? = LocalCategories.bySlug(slug)
}
