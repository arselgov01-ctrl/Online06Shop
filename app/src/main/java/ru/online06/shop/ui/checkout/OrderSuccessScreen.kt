package ru.online06.shop.ui.checkout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.online06.shop.R
import ru.online06.shop.domain.model.DeliveryType
import ru.online06.shop.domain.model.Order
import ru.online06.shop.domain.model.OrderStatus
import ru.online06.shop.ui.components.EmptyState
import ru.online06.shop.ui.components.ErrorState
import ru.online06.shop.ui.components.LoadingState
import ru.online06.shop.ui.components.OrderSummary
import ru.online06.shop.ui.contact.orderMessage
import ru.online06.shop.ui.navigation.LocalAppSnackbar
import ru.online06.shop.util.MessengerSender
import ru.online06.shop.util.SendResult
import ru.online06.shop.ui.theme.Online06Theme
import ru.online06.shop.ui.theme.ProductCardShape
import ru.online06.shop.ui.theme.extended
import ru.online06.shop.util.UiState
import ru.online06.shop.util.toOrderDate
import ru.online06.shop.util.toPrice

/**
 * ЗАКАЗ ОФОРМЛЕН.
 *
 * Показывает номер, дату, состав и сумму заказа.
 * Кнопка «Отправить заказ менеджеру» открывает экран выбора мессенджера
 * (шаг 7). Дублирующая кнопка нужна, потому что клиент может
 * случайно закрыть приложение до отправки.
 */
@Composable
fun OrderSuccessScreen(
    orderId: Long,
    onSendToManager: () -> Unit,
    onContinueShopping: () -> Unit,
    viewModel: OrderSuccessViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    when (val value = state) {
        is UiState.Loading -> LoadingState()

        is UiState.Error -> ErrorState(message = value.message)

        is UiState.Empty -> EmptyState(
            title = stringResource(R.string.order_not_found),
            subtitle = stringResource(R.string.order_not_found_hint),
            actionText = stringResource(R.string.order_continue),
            onAction = onContinueShopping
        )

        is UiState.Success -> {
            AutoSendToManager(order = value.data, viewModel = viewModel)
            OrderSuccessContent(
                order = value.data,
                onSendToManager = onSendToManager,
                onContinueShopping = onContinueShopping
            )
        }
    }
}

/**
 * Сразу после оформления открывает мессенджер менеджера с готовым текстом заказа (как на сайте):
 * в WhatsApp текст подставляется сам, в Telegram и Max он копируется в буфер обмена.
 * Срабатывает один раз на заказ (флаг переживает поворот экрана); повторно — кнопкой ниже.
 */
@Composable
private fun AutoSendToManager(order: Order, viewModel: OrderSuccessViewModel) {
    val context = LocalContext.current
    val snackbar = LocalAppSnackbar.current
    var sent by rememberSaveable(order.id) { mutableStateOf(false) }
    val message = orderMessage(order)

    LaunchedEffect(order.id) {
        if (sent) return@LaunchedEffect
        sent = true
        val messenger = viewModel.currentMessenger()
        val result = MessengerSender.send(context, messenger, message)
        val text = when (result) {
            SendResult.OPENED -> R.string.contact_whatsapp_opened
            SendResult.COPIED_AND_OPENED -> R.string.contact_copied_hint
            SendResult.OPENED_IN_BROWSER -> R.string.contact_browser_opened
            SendResult.FAILED -> R.string.contact_failed
        }
        snackbar.showSnackbar(context.getString(text))
    }
}

@Composable
private fun OrderSuccessContent(
    order: Order,
    onSendToManager: () -> Unit,
    onContinueShopping: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "banner") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.extended.inStock,
                    modifier = Modifier.size(72.dp)
                )
                Text(
                    text = stringResource(R.string.order_success_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.order_success_subtitle_sent),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "number") {
            Surface(
                shape = ProductCardShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.order_number_label, order.number),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = order.createdAt.toOrderDate(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = stringResource(R.string.order_status_label, order.status.toLabel()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // --- Состав заказа --------------------------------------------------
        item(key = "items") {
            Surface(
                shape = ProductCardShape,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.order_items_title),
                        style = MaterialTheme.typography.titleMedium
                    )

                    order.items.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(
                                        R.string.order_item_quantity,
                                        item.quantity,
                                        item.price.toPrice()
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = item.total.toPrice(),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    OrderSummary(
                        itemsTotal = order.itemsTotal,
                        deliveryCost = order.deliveryCost,
                        total = order.total
                    )
                }
            }
        }

        // --- Данные получения ----------------------------------------------
        item(key = "delivery_info") {
            Surface(
                shape = ProductCardShape,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = when (order.deliveryType) {
                            DeliveryType.COURIER -> stringResource(R.string.checkout_delivery_courier)
                            DeliveryType.PICKUP -> stringResource(R.string.checkout_delivery_pickup)
                        },
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = order.customer.address.ifBlank {
                            stringResource(R.string.checkout_address_placeholder)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = order.customer.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = order.customer.phone,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // --- Кнопки ---------------------------------------------------------
        item(key = "buttons") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onSendToManager,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.extended.price,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Text(text = stringResource(R.string.order_send_again), style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onContinueShopping,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(text = stringResource(R.string.order_continue))
                }
            }
        }
    }
}

/** Подпись статуса заказа. Пока статусы меняет менеджер, здесь только «Новый». */
@Composable
private fun OrderStatus.toLabel(): String = when (this) {
    OrderStatus.NEW -> stringResource(R.string.order_status_new)
    OrderStatus.CONFIRMED -> stringResource(R.string.order_status_confirmed)
    OrderStatus.ASSEMBLING -> stringResource(R.string.order_status_assembling)
    OrderStatus.READY -> stringResource(R.string.order_status_ready)
    OrderStatus.DELIVERED -> stringResource(R.string.order_status_delivered)
    OrderStatus.CANCELLED -> stringResource(R.string.order_status_cancelled)
}

@Preview(showBackground = true, name = "Заказ оформлен — блок статуса")
@Composable
private fun OrderSuccessPreview() {
    Online06Theme(darkTheme = false) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OrderSummary(itemsTotal = 11970, deliveryCost = 199, total = 12169)
            Text(text = "06-000001".let { stringResource(R.string.order_number_label, it) })
        }
    }
}
