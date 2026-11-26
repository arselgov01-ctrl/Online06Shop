package ru.online06.shop.ui.product

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import ru.online06.shop.domain.model.Availability
import ru.online06.shop.domain.model.Product
import ru.online06.shop.ui.components.ErrorState
import ru.online06.shop.ui.components.LoadingState
import ru.online06.shop.ui.components.PriceText
import ru.online06.shop.ui.components.ProductGallery
import ru.online06.shop.ui.components.QuantityStepper
import ru.online06.shop.ui.navigation.LocalAppSnackbar
import ru.online06.shop.ui.theme.Online06Theme
import ru.online06.shop.ui.theme.extended
import ru.online06.shop.util.ShareIntent
import ru.online06.shop.util.UiState
import ru.online06.shop.util.toPrice

/**
 * КАРТОЧКА ТОВАРА.
 *
 * Сверху вниз:
 *  - панель: «назад», сердечко избранного, «поделиться»;
 *  - галерея фото со свайпом;
 *  - название, наличие, цены;
 *  - описание и характеристики;
 *  - кнопка «Написать менеджеру»;
 *  - закреплённый низ: счётчик количества, сумма, кнопка «В корзину».
 */
@Composable
fun ProductScreen(
    productId: String,
    onBack: () -> Unit,
    onOpenContact: (String) -> Unit,
    onOpenProduct: (String) -> Unit,
    viewModel: ProductViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = LocalAppSnackbar.current
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.messages.collect { resId -> snackbar.showSnackbar(context.getString(resId)) }
    }

    when (val value = state) {
        is UiState.Loading -> LoadingState()

        is UiState.Error -> ErrorState(message = value.message, onRetry = viewModel::retry)

        is UiState.Empty -> ErrorState(
            message = stringResource(R.string.product_not_found),
            onRetry = viewModel::retry
        )

        is UiState.Success -> ProductContent(
            data = value.data,
            onBack = onBack,
            onOpenContact = onOpenContact,
            onAddToCart = viewModel::addToCart,
            onToggleFavorite = viewModel::toggleFavorite,
            onIncrease = viewModel::increaseQuantity,
            onDecrease = viewModel::decreaseQuantity
        )
    }
}

@Composable
private fun ProductContent(
    data: ProductUiState,
    onBack: () -> Unit,
    onOpenContact: (String) -> Unit,
    onAddToCart: (Product, Int) -> Unit,
    onToggleFavorite: (Product) -> Unit,
    onIncrease: (Int, Int) -> Unit,
    onDecrease: (Int) -> Unit
) {
    val product = data.product
    val context = LocalContext.current

    // Строковые ресурсы читаются только в composable-контексте,
    // поэтому выносим их сюда, а в onClick используем готовые значения.
    val shareText = stringResource(
        R.string.product_share_text,
        product.name,
        product.price.toPrice(),
        product.id
    )
    val shareTitle = stringResource(R.string.share)

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "toolbar") {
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
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(onClick = { onToggleFavorite(product) }) {
                        Icon(
                            imageVector = if (data.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = stringResource(R.string.favorites),
                            tint = if (data.isFavorite) {
                                MaterialTheme.extended.price
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    IconButton(
                        onClick = { ShareIntent.share(context, shareText, shareTitle) }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = stringResource(R.string.share),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item(key = "gallery") {
                ProductGallery(
                    images = product.images,
                    contentDescription = product.name,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            item(key = "title") {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    StockLabel(product = product)
                }
            }

            item(key = "price") {
                PriceText(
                    price = product.price,
                    oldPrice = product.oldPrice,
                    showDiscountBadge = product.hasDiscount,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            if (product.description.isNotBlank()) {
                item(key = "description") {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.description_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = product.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (product.specs.isNotEmpty()) {
                item(key = "specs") {
                    SpecsTable(specs = product.specs)
                }
            }

            item(key = "contact") {
                OutlinedButton(
                    onClick = { onOpenContact(product.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Text(text = stringResource(R.string.write_to_manager))
                }
            }
        }

        // --- Закреплённый низ: количество + сумма + кнопка -----------------
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.quantity),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    QuantityStepper(
                        quantity = data.quantity,
                        max = data.maxQuantity,
                        onIncrease = { onIncrease(data.quantity, data.maxQuantity) },
                        onDecrease = { onDecrease(data.quantity) },
                        enabled = product.canBeOrdered
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.product_total),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = data.quantityTotal.toPrice(),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.extended.price
                        )
                    }

                    Button(
                        onClick = { onAddToCart(product, data.quantity) },
                        enabled = product.canBeOrdered,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.extended.price,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text(
                            text = if (product.canBeOrdered) {
                                stringResource(R.string.add_to_cart)
                            } else {
                                stringResource(R.string.out_of_stock)
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

/** Таблица характеристик: «ключ — значение» с разделителями. */
@Composable
private fun SpecsTable(specs: List<Product.Spec>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = stringResource(R.string.specifications),
            style = MaterialTheme.typography.titleMedium
        )
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                specs.forEachIndexed { index, spec ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = spec.key,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(140.dp)
                        )
                        Text(
                            text = spec.value,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.End
                        )
                    }
                    if (index != specs.lastIndex) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                        )
                    }
                }
            }
        }
    }
}

/** Наличие товара цветом. */
@Composable
private fun StockLabel(product: Product) {
    val (text, color) = when (product.availability) {
        Availability.IN_STOCK ->
            stringResource(R.string.in_stock, product.stock) to MaterialTheme.extended.inStock
        Availability.LOW ->
            stringResource(R.string.low_stock, product.stock) to MaterialTheme.extended.lowStock
        Availability.OUT_OF_STOCK ->
            stringResource(R.string.out_of_stock) to MaterialTheme.extended.outOfStock
    }
    Text(text = text, style = MaterialTheme.typography.labelLarge, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Preview(showBackground = true, name = "Карточка товара — состояния")
@Composable
private fun ProductScreenStatesPreview() {
    Online06Theme(darkTheme = false) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(12.dp)) {
            PriceText(price = 7990, oldPrice = 9490, showDiscountBadge = true)
            QuantityStepper(quantity = 2, max = 12, onIncrease = { }, onDecrease = { })
            Text(text = 12990L.toPrice(), style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Preview(showBackground = true, name = "Ошибка карточки товара")
@Composable
private fun ProductErrorPreview() {
    Online06Theme(darkTheme = false) {
        ErrorState(
            message = stringResource(R.string.common_error_unknown),
            onRetry = { }
        )
    }
}
