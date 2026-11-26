package ru.online06.shop.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import ru.online06.shop.data.local.dao.CartDao
import ru.online06.shop.data.local.entity.CartItemEntity
import ru.online06.shop.data.local.mapper.toDomain
import ru.online06.shop.domain.model.CartItem
import ru.online06.shop.domain.repository.CartRepository
import ru.online06.shop.domain.repository.ProductRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * ЛОКАЛЬНАЯ реализация корзины.
 * В таблице лежат только id и количество, товары подставляются из каталога:
 * цена всегда актуальная, а корзина не дублирует данные каталога.
 */
@Singleton
class LocalCartRepository @Inject constructor(
    private val cartDao: CartDao,
    private val productRepository: ProductRepository
) : CartRepository {

    override fun observeCart(): Flow<List<CartItem>> =
        combine(cartDao.observeAll(), productRepository.observeAll()) { rows, products ->
            val byId = products.associateBy { it.id }
            rows.mapNotNull { row ->
                byId[row.productId]?.let { product -> row.toDomain(product) }
            }
        }

    override fun observeCount(): Flow<Int> = cartDao.observeTotalQuantity()

    override fun observeItemsTotal(): Flow<Long> =
        observeCart().map { items -> items.sumOf { it.total } }

    override suspend fun add(productId: String, quantity: Int) {
        if (quantity <= 0) return
        val existing = cartDao.find(productId)
        val newQuantity = (existing?.quantity ?: 0) + quantity
        cartDao.upsert(CartItemEntity(productId = productId, quantity = newQuantity, addedAt = now()))
    }

    override suspend fun setQuantity(productId: String, quantity: Int) {
        if (quantity <= 0) {
            cartDao.delete(productId)
            return
        }
        cartDao.upsert(CartItemEntity(productId = productId, quantity = quantity, addedAt = now()))
    }

    override suspend fun remove(productId: String) {
        cartDao.delete(productId)
    }

    override suspend fun clear() {
        cartDao.clear()
    }

    private fun now(): Long = System.currentTimeMillis()
}
