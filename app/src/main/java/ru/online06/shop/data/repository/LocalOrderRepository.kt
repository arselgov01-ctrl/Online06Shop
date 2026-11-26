package ru.online06.shop.data.repository

import androidx.room.withTransaction
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import ru.online06.shop.AppConfig
import ru.online06.shop.data.local.AppDatabase
import ru.online06.shop.data.local.dao.CartDao
import ru.online06.shop.data.local.entity.OrderEntity
import ru.online06.shop.data.local.mapper.toDomain
import ru.online06.shop.di.IoDispatcher
import ru.online06.shop.domain.model.CartItem
import ru.online06.shop.domain.model.Order
import ru.online06.shop.domain.model.OrderDraft
import ru.online06.shop.domain.model.OrderStatus
import ru.online06.shop.domain.model.deliveryCost
import ru.online06.shop.domain.repository.OrderRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * ЛОКАЛЬНАЯ реализация истории заказов (Room).
 *
 * Оформление заказа — одна транзакция: создать заказ, записать позиции,
 * очистить корзину. Так корзина никогда не «зависнет» с уже купленными товарами.
 */
@Singleton
class LocalOrderRepository @Inject constructor(
    private val database: AppDatabase,
    private val cartDao: CartDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : OrderRepository {

    private val orderDao = database.orderDao()

    override fun observeAll(): Flow<List<Order>> =
        orderDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun getById(id: Long): Order? = withContext(ioDispatcher) {
        orderDao.getById(id)?.toDomain()
    }

    override suspend fun place(draft: OrderDraft): Order = withContext(ioDispatcher) {
        val itemsTotal = draft.items.sumOf { it.total }
        val delivery = deliveryCost(itemsTotal, draft.deliveryType)
        val total = itemsTotal + delivery
        val createdAt = System.currentTimeMillis()
        val comment = draft.comment?.trim()?.takeIf { it.isNotEmpty() }

        var created: Order? = null

        database.withTransaction {
            val base = OrderEntity(
                id = 0,
                number = "",
                createdAt = createdAt,
                customerName = draft.customer.name.trim(),
                customerPhone = draft.customer.phone.trim(),
                customerAddress = draft.customer.address.trim(),
                comment = comment,
                deliveryType = draft.deliveryType.name,
                paymentType = draft.paymentType.name,
                itemsTotal = itemsTotal,
                deliveryCost = delivery,
                total = total,
                status = OrderStatus.NEW.name
            )

            val orderId = orderDao.insertOrder(base)
            orderDao.insertItems(draft.items.map { item -> item.toOrderItemEntity(orderId) })

            // Номер заказа строится из локального id: 06-000007
            val withNumber = base.copy(id = orderId, number = orderNumber(orderId))
            orderDao.updateOrder(withNumber)

            cartDao.clear()

            created = Order(
                id = orderId,
                number = withNumber.number,
                createdAt = createdAt,
                customer = draft.customer,
                deliveryType = draft.deliveryType,
                paymentType = draft.paymentType,
                comment = comment,
                items = draft.items.map { item -> item.toOrderItem() },
                itemsTotal = itemsTotal,
                deliveryCost = delivery,
                total = total,
                status = OrderStatus.NEW
            )
        }

        // К этому моменту created гарантированно заполнен внутри транзакции.
        checkNotNull(created)
    }

    override suspend fun updateStatus(orderId: Long, status: OrderStatus) = withContext(ioDispatcher) {
        orderDao.updateStatus(orderId, status.name)
        Unit
    }

    /** Номер заказа вида «06-000007» (префикс — в AppConfig.ORDER_NUMBER_PREFIX). */
    private fun orderNumber(id: Long): String = AppConfig.ORDER_NUMBER_PREFIX + id.toString().padStart(6, '0')

    private fun CartItem.toOrderItemEntity(orderId: Long): ru.online06.shop.data.local.entity.OrderItemEntity =
        ru.online06.shop.data.local.entity.OrderItemEntity(
            orderId = orderId,
            productId = product.id,
            name = product.name,
            price = product.price,
            quantity = quantity
        )

    private fun CartItem.toOrderItem(): Order.OrderItem = Order.OrderItem(
        productId = product.id,
        name = product.name,
        price = product.price,
        quantity = quantity
    )
}
