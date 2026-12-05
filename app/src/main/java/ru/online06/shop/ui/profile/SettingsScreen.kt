package ru.online06.shop.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.online06.shop.AppConfig
import ru.online06.shop.R
import ru.online06.shop.ui.components.LegalLinks
import ru.online06.shop.domain.model.Customer
import ru.online06.shop.domain.model.PreferredMessenger
import ru.online06.shop.domain.model.ThemeMode
import ru.online06.shop.ui.components.ErrorState
import ru.online06.shop.ui.components.LoadingState
import ru.online06.shop.ui.navigation.LocalAppSnackbar
import ru.online06.shop.ui.theme.extended
import ru.online06.shop.util.PhoneMask
import ru.online06.shop.util.UiState

/**
 * НАСТРОЙКИ (шестерёнка на экране профиля).
 *
 * Здесь всё второстепенное: мои данные, мессенджер по умолчанию, тема оформления,
 * контакты магазина и очистка данных телефона.
 */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenContact: () -> Unit,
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
        is UiState.Empty -> Unit
        is UiState.Success -> SettingsContent(
            data = value.data,
            onBack = onBack,
            onOpenContact = onOpenContact,
            onSaveCustomer = viewModel::saveCustomer,
            onMessengerSelected = viewModel::setMessenger,
            onThemeSelected = viewModel::setThemeMode,
            onClearData = viewModel::clearPersonalData
        )
    }
}

@Composable
private fun SettingsContent(
    data: ProfileUiState,
    onBack: () -> Unit,
    onOpenContact: () -> Unit,
    onSaveCustomer: (Customer) -> Unit,
    onMessengerSelected: (PreferredMessenger) -> Unit,
    onThemeSelected: (ThemeMode) -> Unit,
    onClearData: () -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }

        // --- Мои данные ------------------------------------------------------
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

        // --- Документы ---------------------------------------------------------
        item(key = "legal") {
            Section(title = stringResource(R.string.legal_title)) {
                LegalLinks()
            }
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
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }

    if (showEditDialog) {
        CustomerEditDialog(
            initial = data.customer ?: Customer(),
            onDismiss = { showEditDialog = false },
            onSave = { updated ->
                onSaveCustomer(updated)
                showEditDialog = false
            }
        )
    }
}
