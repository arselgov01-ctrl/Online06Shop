package ru.online06.shop.ui.checkout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.online06.shop.R
import ru.online06.shop.domain.model.DeliveryType
import ru.online06.shop.domain.model.PaymentType
import ru.online06.shop.ui.components.ConsentCheckbox
import ru.online06.shop.ui.components.ErrorState
import ru.online06.shop.ui.components.LoadingState
import ru.online06.shop.ui.components.OrderSummary
import ru.online06.shop.ui.components.PhoneField
import ru.online06.shop.ui.navigation.LocalAppSnackbar
import ru.online06.shop.ui.theme.Online06Theme
import ru.online06.shop.ui.theme.ProductCardShape
import ru.online06.shop.ui.theme.extended
import ru.online06.shop.util.UiState
import ru.online06.shop.util.toPrice

/**
 * ОФОРМЛЕНИЕ ЗАКАЗА.
 *
 * Блоки: данные клиента (имя, телефон с маской, адрес, комментарий),
 * способ получения (курьер / самовывоз с адресом склада),
 * способ оплаты (наличными при получении), разбивка суммы и кнопка подтверждения.
 *
 * После успешного оформления NavHost переводит на экран «Заказ оформлен»:
 * корзина уже очищена репозиторием заказов.
 */
@Composable
fun CheckoutScreen(
    onBack: () -> Unit,
    onOrderPlaced: (Long) -> Unit,
    viewModel: CheckoutViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val snackbar = LocalAppSnackbar.current
    val context = LocalContext.current

    // Подставляем сохранённые данные клиента один раз.
    LaunchedEffect(Unit) {
        viewModel.messages.collect { resId -> snackbar.showSnackbar(context.getString(resId)) }
    }

    when (val value = state) {
        is UiState.Loading -> LoadingState()

        is UiState.Error -> ErrorState(message = value.message)

        // Корзина пуста: вернуться назад, а не показывать «пустую» форму.
        is UiState.Empty -> ErrorState(
            message = stringResource(R.string.checkout_cart_empty),
            onRetry = onBack
        )

        is UiState.Success -> {
            LaunchedEffect(value.data.savedCustomer.phone) {
                viewModel.applySavedCustomer(value.data.savedCustomer)
            }

            CheckoutContent(
                data = value.data,
                isSubmitting = isSubmitting,
                onBack = onBack,
                onNameChanged = viewModel::setName,
                onPhoneChanged = viewModel::setPhone,
                onAddressChanged = viewModel::setAddress,
                onCommentChanged = viewModel::setComment,
                onDeliveryTypeChanged = viewModel::setDeliveryType,
                onConfirm = { viewModel.placeOrder { order -> onOrderPlaced(order.id) } }
            )
        }
    }
}

@Composable
private fun CheckoutContent(
    data: CheckoutUiState,
    isSubmitting: Boolean,
    onBack: () -> Unit,
    onNameChanged: (String) -> Unit,
    onPhoneChanged: (String) -> Unit,
    onAddressChanged: (String) -> Unit,
    onCommentChanged: (String) -> Unit,
    onDeliveryTypeChanged: (DeliveryType) -> Unit,
    onConfirm: () -> Unit
) {
    // Без согласия на обработку персональных данных заказ оформить нельзя.
    var agreed by rememberSaveable { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // --- Шапка ---------------------------------------------------------
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.common_back),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = stringResource(R.string.checkout_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }

        // --- Данные клиента ------------------------------------------------
        item(key = "customer") {
            SectionCard(title = stringResource(R.string.checkout_customer_title)) {
                FieldWithError(
                    value = data.name,
                    onValueChange = onNameChanged,
                    label = stringResource(R.string.checkout_name_label),
                    errorText = if (FieldError.NAME_TOO_SHORT in data.errors) {
                        stringResource(R.string.checkout_name_error)
                    } else {
                        null
                    },
                    keyboardType = KeyboardType.Text,
                    singleLine = true
                )

                PhoneField(
                    value = data.maskedPhone,
                    onValueChange = onPhoneChanged,
                    label = stringResource(R.string.checkout_phone_label),
                    errorText = if (FieldError.PHONE_INVALID in data.errors) {
                        stringResource(R.string.checkout_phone_error)
                    } else {
                        null
                    },
                    // Скобки и дефисы подставляются сами, вводить нужно только цифры.
                    placeholder = stringResource(R.string.checkout_phone_placeholder),
                    modifier = Modifier.fillMaxWidth()
                )

                if (data.needsAddress) {
                    FieldWithError(
                        value = data.address,
                        onValueChange = onAddressChanged,
                        label = stringResource(R.string.checkout_address_label),
                        errorText = if (FieldError.ADDRESS_TOO_SHORT in data.errors) {
                            stringResource(R.string.checkout_address_error)
                        } else {
                            null
                        },
                        keyboardType = KeyboardType.Text,
                        singleLine = false,
                        placeholder = stringResource(R.string.checkout_address_placeholder)
                    )
                }

                OutlinedTextField(
                    value = data.comment,
                    onValueChange = onCommentChanged,
                    label = { Text(text = stringResource(R.string.checkout_comment_label)) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = ProductCardShape,
                    minLines = 2,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
                )
            }
        }

        // --- Способ получения ----------------------------------------------
        item(key = "delivery") {
            SectionCard(title = stringResource(R.string.checkout_delivery_title)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = data.deliveryType == DeliveryType.COURIER,
                        onClick = { onDeliveryTypeChanged(DeliveryType.COURIER) },
                        label = { Text(text = stringResource(R.string.checkout_delivery_courier)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                    FilterChip(
                        selected = data.deliveryType == DeliveryType.PICKUP,
                        onClick = { onDeliveryTypeChanged(DeliveryType.PICKUP) },
                        label = { Text(text = stringResource(R.string.checkout_delivery_pickup)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }

                when (data.deliveryType) {
                    DeliveryType.COURIER -> Text(
                        text = stringResource(R.string.checkout_delivery_courier_hint, data.deliveryCostValue.toPrice()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Адрес и часы работы склада берутся из AppConfig.
                    DeliveryType.PICKUP -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.checkout_pickup_address, data.pickupAddress),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.checkout_pickup_hours, data.pickupHours),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = data.pickupHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.extended.inStock
                        )
                    }
                }
            }
        }

        // --- Способ оплаты --------------------------------------------------
        item(key = "payment") {
            SectionCard(title = stringResource(R.string.checkout_payment_title)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = data.paymentType == PaymentType.CASH_ON_DELIVERY,
                        onClick = { }
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.checkout_payment_cash),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.checkout_payment_cash_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // --- Итог -----------------------------------------------------------
        item(key = "summary") {
            Surface(
                shape = ProductCardShape,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    OrderSummary(
                        itemsTotal = data.itemsTotal,
                        deliveryCost = data.deliveryCostValue,
                        total = data.total,
                        itemsLabel = stringResource(R.string.checkout_items_label, data.itemCount)
                    )

                    if (FieldError.ORDER_TOO_SMALL in data.errors) {
                        Text(
                            text = stringResource(R.string.checkout_min_order_error, data.minOrderSum.toPrice()),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.extended.outOfStock,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }

        // --- Согласие на обработку данных -------------------------------------
        item(key = "consent") {
            ConsentCheckbox(
                checked = agreed,
                onCheckedChange = { agreed = it },
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }

        // --- Кнопка подтверждения -------------------------------------------
        item(key = "confirm") {
            Button(
                onClick = onConfirm,
                enabled = agreed && !isSubmitting && !data.hasBlockingErrors,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(54.dp)
            ) {
                Text(
                    text = if (isSubmitting) {
                        stringResource(R.string.checkout_submitting)
                    } else {
                        stringResource(R.string.checkout_confirm)
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

/** Карточка-секция формы с заголовком. */
@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = ProductCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            content()
        }
    }
}

/** Поле ввода с подписью об ошибке. */
@Composable
private fun FieldWithError(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    errorText: String?,
    keyboardType: KeyboardType,
    singleLine: Boolean,
    placeholder: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(text = label) },
        placeholder = placeholder?.let { { Text(text = it) } },
        isError = errorText != null,
        supportingText = errorText?.let { { Text(text = it) } },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 2,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = ProductCardShape,
        modifier = Modifier.fillMaxWidth()
    )
}

@Preview(showBackground = true, name = "Оформление — карточка секции")
@Composable
private fun CheckoutSectionPreview() {
    Online06Theme(darkTheme = false) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(16.dp)) {
            SectionCard(title = stringResource(R.string.checkout_delivery_title)) {
                Text(text = stringResource(R.string.checkout_pickup_address, "г. Магас, ул. Строителей, 12"))
            }
            OrderSummary(itemsTotal = 11970, deliveryCost = 199, total = 12169)
        }
    }
}
