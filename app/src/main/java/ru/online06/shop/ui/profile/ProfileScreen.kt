package ru.online06.shop.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.online06.shop.AppConfig
import ru.online06.shop.R
import ru.online06.shop.domain.model.Customer
import ru.online06.shop.domain.model.DeliveryType
import ru.online06.shop.domain.model.Order
import ru.online06.shop.domain.model.PreferredMessenger
import ru.online06.shop.domain.model.ThemeMode
import ru.online06.shop.ui.components.ErrorState
import ru.online06.shop.ui.components.LoadingState
import ru.online06.shop.ui.components.OrderSummary
import ru.online06.shop.ui.contact.toLabel
import ru.online06.shop.ui.navigation.LocalAppSnackbar
import ru.online06.shop.ui.theme.Online06Theme
import ru.online06.shop.ui.theme.ProductCardShape
import ru.online06.shop.ui.theme.extended
import ru.online06.shop.util.PhoneMask
import ru.online06.shop.util.UiState
import ru.online06.shop.util.toOrderDate
import ru.online06.shop.util.toPrice

/**
 * ПРОФИЛЬ.
 *
 * Секции: данные клиента (с редактированием), избранное, мессенджер по умолчанию,
 * тема оформления, история заказов с повтором, контакты магазина, «О приложении».
 *
 * Все данные хранятся только на телефоне: кнопка «Стереть мои данные»
 * удаляет их без обращения к какому-либо серверу.
 */
@Composable
fun ProfileScreen(
    onOpenFavorites: () -> Unit,
    onOpenContact: () -> Unit,
    onOpenAbout: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = LocalAppSnackbar.current
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.messages.collect { resId -> snackbar.showSnackbar(context.getString(resId)) }
    }

    when (val value = state) {
        is UiState.Loading -> LoadingState()

        is UiState.Error -> ErrorState(message = value.message)

        is UiState.Empty -> Unit // данных нет — ничего не показываем

        is UiState.Success -> ProfileContent(
            data = value.data,
            onOpenFavorites = onOpenFavorites,
            onOpenContact = onOpenContact,
            onOpenAbout = onOpenAbout,
            onSaveCustomer = viewModel::saveCustomer,
            onRepeatOrder = viewModel::repeatOrder,
            onMessengerSelected = viewModel::setMessenger,
            onThemeSelected = viewModel::setThemeMode,
            onClearData = viewModel::clearPersonalData
        )
    }
}

@Composable
private fun ProfileContent(
    data: ProfileUiState,
    onOpenFavorites: () -> Unit,
    onOpenContact: () -> Unit,
    onOpenAbout: () -> Unit,
    onSaveCustomer: (Customer) -> Unit,
    onRepeatOrder: (Order) -> Unit,
    onMessengerSelected: (PreferredMessenger) -> Unit,
    onThemeSelected: (ThemeMode) -> Unit,
    onClearData: () -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var expandedOrderId by remember { mutableStateOf<Long?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            Text(
                text = stringResource(R.string.nav_profile),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        // --- Данные клиента ------------------------------------------------
        item(key = "customer") {
            Section(title = stringResource(R.string.profile_customer_title)) {
                val customer = data.customer
                if (customer == null || !customer.hasPhone) {
                    Text(
                        text = stringResource(R.string.profile_customer_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = customer.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = PhoneMask.format(customer.phone),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (customer.address.isNotBlank()) {
                        Text(
                            text = customer.address,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Button(onClick = { showEditDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(
                            if (data.customer != null) R.string.profile_edit_data else R.string.profile_fill_data
                        )
                    )
                }
            }
        }

        // --- Избранное ------------------------------------------------------
        item(key = "favorites") {
            LinkRow(
                title = pluralStringResource(R.plurals.favorites_count, data.favoritesCount, data.favoritesCount),
                subtitle = stringResource(R.string.profile_favorites_hint),
                icon = { Icon(imageVector = Icons.Filled.Favorite, contentDescription = null, tint = MaterialTheme.extended.price) },
                onClick = onOpenFavorites
            )
        }

        // --- Мессенджер по умолчанию ---------------------------------------
        item(key = "messenger") {
            Section(title = stringResource(R.string.profile_messenger_title)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PreferredMessenger.entries.forEach { messenger ->
                        FilterChip(
                            selected = data.messenger == messenger,
                            onClick = { onMessengerSelected(messenger) },
                            label = { Text(text = messengerTitle(messenger)) }
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.profile_messenger_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // --- Тема -----------------------------------------------------------
        item(key = "theme") {
            Section(title = stringResource(R.string.profile_theme_title)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = data.themeMode == mode,
                            onClick = { onThemeSelected(mode) },
                            label = { Text(text = themeTitle(mode)) }
                        )
                    }
                }
            }
        }

        // --- История заказов ------------------------------------------------
        item(key = "orders_title") {
            Text(
                text = stringResource(R.string.profile_orders_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        if (!data.hasOrders) {
            item(key = "orders_empty") {
                Text(
                    text = stringResource(R.string.profile_orders_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else {
            items(data.orders.size, key = { data.orders[it].id }) { index ->
                OrderCard(
                    order = data.orders[index],
                    expanded = expandedOrderId == data.orders[index].id,
                    onToggle = {
                        expandedOrderId = if (expandedOrderId == data.orders[index].id) null else data.orders[index].id
                    },
                    onRepeat = onRepeatOrder
                )
            }
        }

        // --- Контакты --------------------------------------------------------
        item(key = "contacts") {
            Section(title = stringResource(R.string.profile_contacts_title)) {
                ContactLine(value = AppConfig.SHOP_PHONE)
                ContactLine(value = AppConfig.SHOP_EMAIL)
                ContactLine(value = AppConfig.SHOP_SITE)
                Text(
                    text = stringResource(R.string.profile_warehouse, AppConfig.WAREHOUSE_ADDRESS),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.profile_hours, AppConfig.WAREHOUSE_HOURS),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onOpenContact,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.extended.price,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(imageVector = Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(text = stringResource(R.string.write_to_manager))
                }
            }
        }

        // --- О приложении -----------------------------------------------------
        item(key = "about") {
            LinkRow(
                title = stringResource(R.string.about_title),
                subtitle = stringResource(R.string.profile_about_hint),
                icon = { Icon(imageVector = Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                onClick = onOpenAbout
            )
        }

        // --- Стереть данные ----------------------------------------------------
        item(key = "clear") {
            OutlinedButton(
                onClick = onClearData,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Text(text = stringResource(R.string.profile_clear_data), color = MaterialTheme.colorScheme.error)
            }
            Text(
                text = stringResource(R.string.profile_clear_data_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }

    if (showEditDialog) {
        CustomerEditDialog(
            initial = data.customer ?: Customer(),
            onDismiss = { showEditDialog = false },
            onSave = { customer ->
                onSaveCustomer(customer)
                showEditDialog = false
            }
        )
    }
}

/** Карточка заказа в истории: номер, дата, статус, сумма, разворачивается. */
@Composable
private fun OrderCard(
    order: Order,
    expanded: Boolean,
    onToggle: () -> Unit,
    onRepeat: (Order) -> Unit
) {
    Card(
        shape = ProductCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.order_number_label, order.number),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = order.createdAt.toOrderDate(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = order.total.toPrice(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.extended.price
                    )
                    Text(
                        text = order.status.toLabel(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = pluralStringResource(R.plurals.product_count, order.items.size, order.items.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IconButton(onClick = onToggle) {
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = stringResource(R.string.profile_order_expand),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (expanded) {
                order.items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.order_item_quantity, item.quantity, item.price.toPrice()),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = item.total.toPrice(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                OrderSummary(
                    itemsTotal = order.itemsTotal,
                    deliveryCost = order.deliveryCost,
                    total = order.total,
                    itemsLabel = when (order.deliveryType) {
                        DeliveryType.COURIER -> stringResource(R.string.checkout_delivery_courier)
                        DeliveryType.PICKUP -> stringResource(R.string.checkout_delivery_pickup)
                    },
                    deliveryLabel = stringResource(R.string.profile_order_delivery_label),
                    freeDeliveryLabel = stringResource(R.string.summary_free)
                )

                OutlinedButton(
                    onClick = { onRepeat(order) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = stringResource(R.string.profile_repeat_order))
                }
            }
        }
    }
}

/** Диалог редактирования данных клиента. */
@Composable
private fun CustomerEditDialog(
    initial: Customer,
    onDismiss: () -> Unit,
    onSave: (Customer) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var phone by remember { mutableStateOf(PhoneMask.format(initial.phone)) }
    var address by remember { mutableStateOf(initial.address) }

    val nameError = name.trim().length >= 2
    val phoneError = PhoneMask.isValid(phone)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.profile_edit_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(text = stringResource(R.string.checkout_name_label)) },
                    singleLine = true,
                    isError = !nameError,
                    shape = ProductCardShape,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = PhoneMask.format(it) },
                    label = { Text(text = stringResource(R.string.checkout_phone_label)) },
                    singleLine = true,
                    isError = !phoneError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = ProductCardShape,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(text = stringResource(R.string.checkout_address_label)) },
                    minLines = 2,
                    shape = ProductCardShape,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        Customer(
                            name = name.trim(),
                            phone = PhoneMask.normalize(phone),
                            address = address.trim()
                        )
                    )
                },
                enabled = nameError && phoneError
            ) {
                Text(text = stringResource(R.string.profile_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.common_cancel))
            }
        }
    )
}

/** Карточка-секция с заголовком. */
@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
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

/** Строка-ссылка с иконкой слева и стрелкой-подсказкой справа. */
@Composable
private fun LinkRow(
    title: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Card(
        shape = ProductCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            icon()
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Filled.Edit,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ContactLine(value: String) {
    Text(
        text = value,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface
    )
}

/** Подпись мессенджера. */
@Composable
private fun messengerTitle(messenger: PreferredMessenger): String = when (messenger) {
    PreferredMessenger.WHATSAPP -> stringResource(R.string.contact_messenger_whatsapp)
    PreferredMessenger.TELEGRAM -> stringResource(R.string.contact_messenger_telegram)
    PreferredMessenger.MAX -> stringResource(R.string.contact_messenger_max)
}

/** Подпись режима темы. */
@Composable
private fun themeTitle(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
    ThemeMode.LIGHT -> stringResource(R.string.theme_light)
    ThemeMode.DARK -> stringResource(R.string.theme_dark)
}

@Preview(showBackground = true, name = "Профиль — секции")
@Composable
private fun ProfileSectionsPreview() {
    Online06Theme(darkTheme = false) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.height(420.dp)) {
            Section(title = stringResource(R.string.profile_messenger_title)) {
                Text(text = stringResource(R.string.profile_messenger_hint))
            }
            OrderSummary(itemsTotal = 11970, deliveryCost = 199, total = 12169)
        }
    }
}
