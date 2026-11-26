package ru.online06.shop.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import ru.online06.shop.data.local.dao.FavoriteDao
import ru.online06.shop.data.local.entity.FavoriteEntity
import ru.online06.shop.domain.model.Product
import ru.online06.shop.domain.repository.FavoriteRepository
import ru.online06.shop.domain.repository.ProductRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * ЛОКАЛЬНАЯ реализация избранного.
 * В таблице — только id товара, поэтому при изменении цены в каталоге
 * избранное всегда показывает актуальную стоимость.
 */
@Singleton
class LocalFavoriteRepository @Inject constructor(
    private val favoriteDao: FavoriteDao,
    private val productRepository: ProductRepository
) : FavoriteRepository {

    override fun observeFavorites(): Flow<List<Product>> =
        combine(favoriteDao.observeAll(), productRepository.observeAll()) { rows, products ->
            val byId = products.associateBy { it.id }
            rows.mapNotNull { row -> byId[row.productId] }
        }

    override fun observeFavoriteIds(): Flow<Set<String>> =
        favoriteDao.observeIds().map { ids -> ids.toSet() }

    override suspend fun toggle(product: Product) {
        if (favoriteDao.exists(product.id)) {
            favoriteDao.delete(product.id)
        } else {
            favoriteDao.insert(FavoriteEntity(productId = product.id, addedAt = System.currentTimeMillis()))
        }
    }

    override suspend fun isFavorite(productId: String): Boolean = favoriteDao.exists(productId)
}
