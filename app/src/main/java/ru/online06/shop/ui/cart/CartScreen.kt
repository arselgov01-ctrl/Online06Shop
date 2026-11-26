package ru.online06.shop.ui.cart

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.online06.shop.R
import ru.online06.shop.domain.model.CartItem
import ru.online06.shop.domain.model.Product
import ru.online06.shop.ui.components.EmptyState
import ru.online06.shop.ui.components.ErrorState
import ru.online06.shop.ui.components.LoadingState
import ru.online06.shop.ui.components.OrderSummary
import ru.online06.shop.ui.components.PriceText
import ru.online06.shop.ui.components.ProductImage
import ru.online06.shop.ui.components.QuantityStepper
import ru.online06.shop.ui.theme.Online06Theme
import ru.online06.shop.ui.theme.ProductCardShape
import ru.online06.shop.ui.theme.extended
import ru.online06.shop.util.UiState
import ru.online06.shop.util.toPrice

/**
 * КОРЗИНА.
 *
 * Список позиций с изменением количества и удалением,
 * разбивка суммы и кнопка «Оформить заказ».
 * Пустая корзина предлагает перейти в каталог.
 */
@Composable
fun CartScreen(
    onOpenCheckout: () -> Unit,
    onOpenCatalog: () -> Unit,
    onOpenProduct: (String) -> Unit,
    viewModel: CartViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    when (val value = state) {
        is UiState.Loading -> LoadingState()

        is UiState.Error -> ErrorState(message = value.message)

        is UiState.Empty -> EmptyState(
            title = stringResource(R.string.cart_empty_title),
            subtitle = stringResource(R.string.cart_empty_subtitle),
            actionText = stringResource(R.string.cart_empty_action),
            onAction = onOpenCatalog
        )

        is UiState.Success -> CartContent(
            data = value.data,
            onOpenCheckout = onOpenCheckout,
            onOpenProduct = onOpenProduct,
            onIncrease = viewModel::increase,
            onDecrease = viewModel::decrease,
            onRemove = viewModel::remove,
            onClear = viewModel::clear
        )
    }
}

@Composable
private fun CartContent(
    data: CartUiState,
    onOpenCheckout: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onIncrease: (CartItem) -> Unit,
    onDecrease: (CartItem) -> Unit,
    onRemove: (CartItem) -> Unit,
    onClear: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.nav_cart),
                    style = MaterialTheme.typography.headlineMedium
                )
                TextButton(onClick = onClear) {
                    Text(text = stringResource(R.string.cart_clear))
                }
            }
        }

        // --- Позиции корзины -----------------------------------------------
        items(data.items.size, key = { data.items[it].product.id }) { index ->
            CartItemRow(
                item = data.items[index],
                onOpenProduct = onOpenProduct,
                onIncrease = onIncrease,
                onDecrease = onDecrease,
                onRemove = onRemove
            )
        }

        // --- Разбивка суммы -------------------------------------------------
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
                        itemsTotal = data.summary.itemsTotal,
                        deliveryCost = data.summary.deliveryCost,
                        total = data.summary.total,
                        hint = data.summary.untilFreeDelivery?.let {
                            stringResource(R.string.cart_until_free_delivery, it.toPrice())
                        }
                    )

                    if (!data.allAvailable) {
                        Text(
                            text = stringResource(R.string.cart_stock_warning),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.extended.outOfStock,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }

        // --- Кнопка оформления ---------------------------------------------
        item(key = "checkout_button") {
            Button(
                onClick = onOpenCheckout,
                enabled = data.allAvailable,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.extended.price,
                    contentColor = Color.White,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 4.dp)
                    .height(54.dp)
            ) {
                Text(
                    text = stringResource(R.string.cart_checkout),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

/** Строка корзины: фото, название, цена, счётчик количества, удаление. */
@Composable
private fun CartItemRow(
    item: CartItem,
    onOpenProduct: (String) -> Unit,
    onIncrease: (CartItem) -> Unit,
    onDecrease: (CartItem) -> Unit,
    onRemove: (CartItem) -> Unit
) {
    Card(
        shape = ProductCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable { onOpenProduct(item.product.id) }
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .background(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp)
                    )
            ) {
                ProductImage(
                    image = item.product.previewImage,
                    contentDescription = item.product.name,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.product.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                PriceText(
                    price = item.product.price,
                    oldPrice = item.product.oldPrice,
                    priceStyle = MaterialTheme.typography.titleMedium,
                    oldPriceStyle = MaterialTheme.typography.labelSmall
                )

                Text(
                    text = stringResource(R.string.cart_item_total, item.total.toPrice()),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.extended.price
                )
            }

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = { onRemove(item) }) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = stringResource(R.string.cart_remove),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                QuantityStepper(
                    quantity = item.quantity,
                    max = item.product.stock,
                    onIncrease = { onIncrease(item) },
                    onDecrease = { onDecrease(item) }
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "Корзина — пусто")
@Composable
private fun CartEmptyPreview() {
    Online06Theme(darkTheme = false) {
        EmptyState(
            title = stringResource(R.string.cart_empty_title),
            subtitle = stringResource(R.string.cart_empty_subtitle),
            actionText = stringResource(R.string.cart_empty_action),
            onAction = { }
        )
    }
}

@Preview(showBackground = true, name = "Строка корзины")
@Composable
private fun CartItemRowPreview() {
    Online06Theme(darkTheme = false) {
        CartItemRow(
            item = CartItem(
                product = Product(
                    id = "t01",
                    name = "Шуруповёрт «МастерПро» 18 В, 2 аккумулятора",
                    categorySlug = "tools",
                    price = 7990,
                    oldPrice = 9490,
                    stock = 12,
                    images = listOf("res:img_tools")
                ),
                quantity = 2
            ),
            onOpenProduct = { },
            onIncrease = { },
            onDecrease = { },
            onRemove = { }
        )
    }
}
