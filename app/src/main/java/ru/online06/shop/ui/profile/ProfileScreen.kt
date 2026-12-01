package ru.online06.shop.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SupportAgent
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
import ru.online06.shop.ui.components.PhoneField
import ru.online06.shop.util.PhoneMask
import ru.online06.shop.util.UiState
import ru.online06.shop.util.toOrderDate
import ru.online06.shop.util.toPrice

/**
 * ПРОФИЛЬ.
 *
 * Крупная аватарка с именем, шестерёнка настроек в углу и два блока строк-меню:
 * «Мои заказы / Избранное / Адреса доставки» и «Способы оплаты / Поддержка / О приложении».
 * Всё второстепенное (тема, мессенджер, мои данные, контакты, стереть данные) — на экране настроек.
 *
 * Все данные хранятся только на телефоне.
 */
@Composable
fun ProfileScreen(
    onOpenFavorites: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenSettings: () -> Unit,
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
            onOpenOrders = onOpenOrders,
            onOpenSettings = onOpenSettings,
            onOpenContact = onOpenContact,
            onOpenAbout = onOpenAbout,
            onSaveCustomer = viewModel::saveCustomer
        )
    }
}

@Composable
private fun ProfileContent(
    data: ProfileUiState,
    onOpenFavorites: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenContact: () -> Unit,
    onOpenAbout: () -> Unit,
    onSaveCustomer: (Customer) -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    val customer = data.customer
    val name = customer?.name?.takeIf { it.isNotBlank() } ?: stringResource(R.string.profile_guest)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- Шапка: шестерёнка, аватар, имя ----------------------------------
        item(key = "header") {
            Box(modifier = Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 8.dp, top = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.settings_title),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(modifier = Modifier.size(116.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(64.dp)
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 3.dp,
                            modifier = Modifier
                                .size(38.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .clickable { showEditDialog = true }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = stringResource(R.string.profile_edit_data),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                    Text(
                        text = stringResource(R.string.profile_welcome),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // --- Заказы, избранное, адрес ---------------------------------------
        item(key = "group_main") {
            MenuGroup {
                MenuRow(
                    icon = Icons.Outlined.Inventory2,
                    title = stringResource(R.string.profile_menu_orders),
                    subtitle = if (data.hasOrders) {
                        stringResource(R.string.profile_orders_count, data.orders.size)
                    } else {
                        null
                    },
                    onClick = onOpenOrders
                )
                MenuRow(
                    icon = Icons.Outlined.FavoriteBorder,
                    title = stringResource(R.string.profile_menu_favorites),
                    subtitle = if (data.favoritesCount > 0) {
                        pluralStringResource(R.plurals.favorites_count, data.favoritesCount, data.favoritesCount)
                    } else {
                        null
                    },
                    onClick = onOpenFavorites
                )
                MenuRow(
                    icon = Icons.Outlined.LocationOn,
                    title = stringResource(R.string.profile_menu_addresses),
                    subtitle = customer?.address?.takeIf { it.isNotBlank() },
                    onClick = { showEditDialog = true },
                    showDivider = false
                )
            }
        }

        // --- Оплата, поддержка, о приложении ---------------------------------
        item(key = "group_info") {
            MenuGroup {
                MenuRow(
                    icon = Icons.Outlined.CreditCard,
                    title = stringResource(R.string.profile_menu_payment),
                    onClick = { showPaymentDialog = true }
                )
                MenuRow(
                    icon = Icons.Outlined.SupportAgent,
                    title = stringResource(R.string.profile_menu_support),
                    onClick = onOpenContact
                )
                MenuRow(
                    icon = Icons.Outlined.Info,
                    title = stringResource(R.string.about_title),
                    onClick = onOpenAbout,
                    showDivider = false
                )
            }
        }
    }

    if (showEditDialog) {
        CustomerEditDialog(
            initial = customer ?: Customer(),
            onDismiss = { showEditDialog = false },
            onSave = { updated ->
                onSaveCustomer(updated)
                showEditDialog = false
            }
        )
    }

    if (showPaymentDialog) {
        AlertDialog(
            onDismissRequest = { showPaymentDialog = false },
            title = { Text(text = stringResource(R.string.profile_menu_payment)) },
            text = { Text(text = stringResource(R.string.profile_payment_text)) },
            confirmButton = {
                TextButton(onClick = { showPaymentDialog = false }) {
                    Text(text = stringResource(R.string.profile_ok))
                }
            }
        )
    }
}

/** Белая скруглённая карточка, внутри — строки меню. */
@Composable
internal fun MenuGroup(content: @Composable () -> Unit) {
    Surface(
        shape = ProductCardShape,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column { content() }
    }
}

/** Строка меню: иконка, название (и пояснение под ним), стрелка справа. */
@Composable
internal fun MenuRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    showDivider: Boolean = true
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(28.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (showDivider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 64.dp)
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
        }
    }
}

/** Карточка заказа в истории: номер, дата, статус, сумма, разворачивается. */
@Composable
internal fun OrderCard(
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
internal fun CustomerEditDialog(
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
                PhoneField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = stringResource(R.string.checkout_phone_label),
                    isError = !phoneError,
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
internal fun Section(title: String, content: @Composable () -> Unit) {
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

@Composable
internal fun ContactLine(value: String) {
    Text(
        text = value,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface
    )
}

/** Подпись мессенджера. */
@Composable
internal fun messengerTitle(messenger: PreferredMessenger): String = when (messenger) {
    PreferredMessenger.WHATSAPP -> stringResource(R.string.contact_messenger_whatsapp)
    PreferredMessenger.TELEGRAM -> stringResource(R.string.contact_messenger_telegram)
    PreferredMessenger.MAX -> stringResource(R.string.contact_messenger_max)
}

/** Подпись режима темы. */
@Composable
internal fun themeTitle(mode: ThemeMode): String = when (mode) {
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
