package ru.online06.shop.ui.contact

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import ru.online06.shop.R
import ru.online06.shop.domain.model.DeliveryType
import ru.online06.shop.domain.model.Order
import ru.online06.shop.domain.model.OrderStatus
import ru.online06.shop.domain.model.PaymentType
import ru.online06.shop.domain.model.Product
import ru.online06.shop.util.toOrderDate
import ru.online06.shop.util.toPrice

/**
 * Готовые тексты для менеджера.
 *
 * Собираются из строковых ресурсов, поэтому правятся в strings.xml,
 * а не в коде. Все функции @Composable — так разрешено читать ресурсы.
 */

/** Вопрос по конкретному товару (кнопка «Написать менеджеру» в карточке). */
@Composable
fun productQuestion(product: Product): String = buildString {
    append(stringResource(R.string.message_greeting))
    append("\n\n")
    append(stringResource(R.string.message_product_line, product.name, product.id, product.price.toPrice()))
    append("\n\n")
    if (product.availability == ru.online06.shop.domain.model.Availability.OUT_OF_STOCK) {
        append(stringResource(R.string.message_product_out_of_stock))
        append("\n")
    }
    append(stringResource(R.string.message_ask_available))
}

/** Общий вопрос без товара и без заказа. */
@Composable
fun generalQuestion(): String =
    stringResource(R.string.message_greeting) + "\n\n" + stringResource(R.string.message_general)

/**
 * Полный текст заказа: номер, состав с количеством и ценой, итог,
 * данные клиента и способ получения.
 */
@Composable
fun orderMessage(order: Order): String = buildString {
    append(stringResource(R.string.message_order_header, order.number, order.createdAt.toOrderDate()))
    append("\n\n")

    order.items.forEachIndexed { index, item ->
        append(
            stringResource(
                R.string.message_order_item,
                index + 1,
                item.name,
                item.quantity,
                item.price.toPrice(),
                item.total.toPrice()
            )
        )
        append("\n")
    }

    append("\n")
    append(stringResource(R.string.message_order_totals, order.itemsTotal.toPrice(), order.deliveryCost.toPrice(), order.total.toPrice()))
    append("\n\n")

    append(stringResource(R.string.message_order_customer, order.customer.name, order.customer.phone))
    append("\n")
    append(
        stringResource(
            R.string.message_order_delivery,
            when (order.deliveryType) {
                DeliveryType.COURIER -> stringResource(R.string.checkout_delivery_courier)
                DeliveryType.PICKUP -> stringResource(R.string.checkout_delivery_pickup)
            },
            order.customer.address.ifBlank { stringResource(R.string.message_pickup_short) }
        )
    )
    append("\n")
    append(
        stringResource(
            R.string.message_order_payment,
            when (order.paymentType) {
                PaymentType.CASH_ON_DELIVERY -> stringResource(R.string.checkout_payment_cash)
            }
        )
    )

    if (!order.comment.isNullOrBlank()) {
        append("\n")
        append(stringResource(R.string.message_order_comment, order.comment))
    }
}

/** Подпись статуса заказа для истории. */
@Composable
fun OrderStatus.toLabel(): String = when (this) {
    OrderStatus.NEW -> stringResource(R.string.order_status_new)
    OrderStatus.CONFIRMED -> stringResource(R.string.order_status_confirmed)
    OrderStatus.ASSEMBLING -> stringResource(R.string.order_status_assembling)
    OrderStatus.READY -> stringResource(R.string.order_status_ready)
    OrderStatus.DELIVERED -> stringResource(R.string.order_status_delivered)
    OrderStatus.CANCELLED -> stringResource(R.string.order_status_cancelled)
}
