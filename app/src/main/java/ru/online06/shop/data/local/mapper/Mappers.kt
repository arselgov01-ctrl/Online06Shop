package ru.online06.shop.data.local.mapper

import ru.online06.shop.data.local.entity.CartItemEntity
import ru.online06.shop.data.local.entity.CustomerEntity
import ru.online06.shop.data.local.entity.OrderEntity
import ru.online06.shop.data.local.entity.OrderItemEntity
import ru.online06.shop.data.local.entity.OrderWithItems
import ru.online06.shop.domain.model.CartItem
import ru.online06.shop.domain.model.Customer
import ru.online06.shop.domain.model.DeliveryType
import ru.online06.shop.domain.model.Order
import ru.online06.shop.domain.model.OrderStatus
import ru.online06.shop.domain.model.PaymentType
import ru.online06.shop.domain.model.Product

/*
 * Преобразование Room-сущностей в доменные модели и обратно.
 * Только здесь перечисления превращаются в строки для БД.
 */

/** OrderEntity → доменный Order. */
fun OrderWithItems.toDomain(): Order {
    val entity = order
    return Order(
        id = entity.id,
        number = entity.number,
        createdAt = entity.createdAt,
        customer = Customer(
            name = entity.customerName,
            phone = entity.customerPhone,
            address = entity.customerAddress
        ),
        deliveryType = DeliveryType.valueOf(entity.deliveryType),
        paymentType = PaymentType.valueOf(entity.paymentType),
        comment = entity.comment,
        items = items.map { it.toDomain() },
        itemsTotal = entity.itemsTotal,
        deliveryCost = entity.deliveryCost,
        total = entity.total,
        status = OrderStatus.valueOf(entity.status)
    )
}

private fun OrderItemEntity.toDomain(): Order.OrderItem = Order.OrderItem(
    productId = productId,
    name = name,
    price = price,
    quantity = quantity
)

/** CustomerEntity → доменный Customer. */
fun CustomerEntity.toDomain(): Customer = Customer(
    name = name,
    phone = phone,
    address = address
)

/** Customer → строка таблицы customer. */
fun Customer.toEntity(now: Long): CustomerEntity = CustomerEntity(
    id = CustomerEntity.CUSTOMER_ID,
    name = name.trim(),
    phone = phone.trim(),
    address = address.trim(),
    updatedAt = now
)

/** Позиция корзины: соединяем количество из БД с товаром из каталога. */
fun CartItemEntity.toDomain(product: Product): CartItem = CartItem(
    product = product,
    quantity = quantity
)

/** Доменный заказ → строка таблицы orders (id проставит БД). */
fun Order.toEntity(): OrderEntity = OrderEntity(
    id = id,
    number = number,
    createdAt = createdAt,
    customerName = customer.name,
    customerPhone = customer.phone,
    customerAddress = customer.address,
    comment = comment,
    deliveryType = deliveryType.name,
    paymentType = paymentType.name,
    itemsTotal = itemsTotal,
    deliveryCost = deliveryCost,
    total = total,
    status = status.name
)

/** Позиция заказа → строка таблицы order_items. */
fun Order.OrderItem.toEntity(orderId: Long): OrderItemEntity = OrderItemEntity(
    orderId = orderId,
    productId = productId,
    name = name,
    price = price,
    quantity = quantity
)
