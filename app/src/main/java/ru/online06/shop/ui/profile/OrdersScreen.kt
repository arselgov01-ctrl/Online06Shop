package ru.online06.shop.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.online06.shop.R
import ru.online06.shop.ui.components.ErrorState
import ru.online06.shop.ui.components.LoadingState
import ru.online06.shop.ui.navigation.LocalAppSnackbar
import ru.online06.shop.util.UiState

/** МОИ ЗАКАЗЫ: история заказов на этом телефоне с повтором заказа. */
@Composable
fun OrdersScreen(
    onBack: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = LocalAppSnackbar.current
    val context = LocalContext.current
    var expandedOrderId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { resId -> snackbar.showSnackbar(context.getString(resId)) }
    }

    when (val value = state) {
        is UiState.Loading -> LoadingState()
        is UiState.Error -> ErrorState(message = value.message)
        is UiState.Empty -> Unit
        is UiState.Success -> {
            val data = value.data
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
                            text = stringResource(R.string.profile_menu_orders),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }

                if (!data.hasOrders) {
                    item(key = "empty") {
                        Text(
                            text = stringResource(R.string.profile_orders_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                } else {
                    items(data.orders.size, key = { data.orders[it].id }) { index ->
                        val order = data.orders[index]
                        OrderCard(
                            order = order,
                            expanded = expandedOrderId == order.id,
                            onToggle = {
                                expandedOrderId = if (expandedOrderId == order.id) null else order.id
                            },
                            onRepeat = viewModel::repeatOrder
                        )
                    }
                }
            }
        }
    }
}
