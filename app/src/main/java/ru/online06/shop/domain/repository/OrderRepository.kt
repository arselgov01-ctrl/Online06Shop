package ru.online06.shop.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.online06.shop.domain.model.Order
import ru.online06.shop.domain.model.OrderDraft
import ru.online06.shop.domain.model.OrderStatus

/**
 * История заказов и оформление нового заказа.
 * Реализация локальная (Room), позже — POST /api/orders + GET /api/orders.
 */
interface OrderRepository {

    /** Все заказы клиента, новые сверху. */
    fun observeAll(): Flow<List<Order>>

    /** Один заказ по идентификатору. */
    suspend fun getById(id: Long): Order?

    /**
     * Оформляет заказ: считает итоги и номер, сохраняет в историю,
     * очищает корзину и возвращает готовый заказ для отправки менеджеру.
     */
    suspend fun place(draft: OrderDraft): Order

    /** Обновляет статус заказа (пригодится, когда появится синхронизация с сервером). */
    suspend fun updateStatus(orderId: Long, status: OrderStatus)
}
