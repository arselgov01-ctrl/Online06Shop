package ru.online06.shop.domain.model

import ru.online06.shop.AppConfig

/** Способ получения заказа. */
enum class DeliveryType {
    /** Доставка курьером — нужен адрес. */
    COURIER,

    /** Самовывоз со склада — адрес подставляется из AppConfig. */
    PICKUP
}

/**
 * Способ оплаты.
 * Сейчас доступен только наличный расчёт при получении, но список уже
 * открыт для расширения: добавьте элемент и кнопку в UI оформления.
 */
enum class PaymentType {
    /** Наличными при получении. */
    CASH_ON_DELIVERY
}

/** Статус заказа в истории. */
enum class OrderStatus {
    /** Только что оформлен, ожидает подтверждения менеджером. */
    NEW,

    /** Менеджер подтвердил заказ. */
    CONFIRMED,

    /** Собирается на складе. */
    ASSEMBLING,

    /** Готов к выдаче / передан курьеру. */
    READY,

    /** Выполнен. */
    DELIVERED,

    /** Отменён. */
    CANCELLED
}

/**
 * Данные клиента, которые вводятся при оформлении заказа
 * и сохраняются на телефоне (Room) для автоподстановки в следующий раз.
 */
data class Customer(
    val name: String = "",
    val phone: String = "",
    val address: String = ""
) {
    /** Заполнено ли имя. */
    val hasName: Boolean get() = name.isNotBlank()

    /** Заполнен ли телефон. */
    val hasPhone: Boolean get() = phone.isNotBlank()

    /** Заполнен ли адрес (нужен только для доставки). */
    val hasAddress: Boolean get() = address.isNotBlank()
}

/**
 * Черновик заказа — то, что экран оформления передаёт репозиторию.
 * Итоги и номер заказа считает репозиторий: это его зона ответственности.
 */
data class OrderDraft(
    val customer: Customer,
    val deliveryType: DeliveryType,
    val paymentType: PaymentType,
    val comment: String?,
    val items: List<CartItem>
)

/**
 * Заказ — доменная модель. Хранится локально (Room), позже уйдёт на сервер.
 */
data class Order(
    val id: Long,
    val number: String,
    val createdAt: Long,
    val customer: Customer,
    val deliveryType: DeliveryType,
    val paymentType: PaymentType,
    val comment: String?,
    val items: List<OrderItem>,
    val itemsTotal: Long,
    val deliveryCost: Long,
    val total: Long,
    val status: OrderStatus
) {
    /** Позиция заказа — снимок товара на момент покупки. */
    data class OrderItem(
        val productId: String,
        val name: String,
        val price: Long,
        val quantity: Int
    ) {
        val total: Long get() = price * quantity
    }

    /** Сколько всего единиц товара в заказе. */
    val totalQuantity: Int
        get() = items.sumOf { it.quantity }
}

/* ---------------------------------------------------------------------
 * Правила расчёта доставки. Используют константы из AppConfig,
 * поэтому менять суммы нужно только там.
 * ------------------------------------------------------------------- */

/** Доставка курьером: бесплатно от суммы AppConfig.FREE_DELIVERY_FROM. */
fun courierDeliveryCost(itemsTotal: Long): Long =
    if (itemsTotal >= AppConfig.FREE_DELIVERY_FROM) 0L else AppConfig.DELIVERY_COST_COURIER

/** Итоговая стоимость доставки по выбранному способу получения. */
fun deliveryCost(itemsTotal: Long, deliveryType: DeliveryType): Long = when (deliveryType) {
    DeliveryType.COURIER -> courierDeliveryCost(itemsTotal)
    DeliveryType.PICKUP -> 0L
}

/** Полная сумма заказа: товары + доставка. */
fun orderTotal(itemsTotal: Long, deliveryType: DeliveryType): Long =
    itemsTotal + deliveryCost(itemsTotal, deliveryType)
