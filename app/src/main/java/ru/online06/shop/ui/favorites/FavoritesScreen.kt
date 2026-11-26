package ru.online06.shop.ui.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.online06.shop.R
import ru.online06.shop.ui.components.EmptyState
import ru.online06.shop.ui.components.ErrorState
import ru.online06.shop.ui.components.LoadingState
import ru.online06.shop.ui.components.ProductGrid
import ru.online06.shop.ui.navigation.LocalAppSnackbar
import ru.online06.shop.ui.theme.Online06Theme
import ru.online06.shop.util.UiState

/**
 * ИЗБРАННОЕ.
 *
 * Сетка избранных товаров по 2 в ряд: сердечко снимает товар со списка,
 * кнопка «В корзину» работает так же, как в каталоге.
 */
@Composable
fun FavoritesScreen(
    onBack: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onOpenCatalog: () -> Unit,
    viewModel: FavoritesViewModel = hiltViewModel()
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

        is UiState.Empty -> EmptyState(
            title = stringResource(R.string.favorites_empty_title),
            subtitle = stringResource(R.string.favorites_empty_subtitle),
            actionText = stringResource(R.string.favorites_empty_action),
            onAction = onOpenCatalog
        )

        is UiState.Success -> FavoritesContent(
            data = value.data,
            onBack = onBack,
            onOpenProduct = onOpenProduct,
            onAddToCart = viewModel.actions::addToCart,
            onToggleFavorite = viewModel.actions::toggleFavorite
        )
    }
}

@Composable
private fun FavoritesContent(
    data: FavoritesUiState,
    onBack: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onAddToCart: (ru.online06.shop.domain.model.Product) -> Unit,
    onToggleFavorite: (ru.online06.shop.domain.model.Product) -> Unit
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
                Column(modifier = Modifier.padding(start = 4.dp)) {
                    Text(
                        text = stringResource(R.string.favorites),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = pluralStringResource(
                            R.plurals.product_count,
                            data.products.size,
                            data.products.size
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item(key = "grid") {
            ProductGrid(
                products = data.products,
                favoriteIds = data.favoriteIds,
                onProductClick = onOpenProduct,
                onToggleFavorite = onToggleFavorite,
                onAddToCart = onAddToCart
            )
        }
    }
}

@Preview(showBackground = true, name = "Избранное — пусто")
@Composable
private fun FavoritesEmptyPreview() {
    Online06Theme(darkTheme = false) {
        EmptyState(
            title = stringResource(R.string.favorites_empty_title),
            subtitle = stringResource(R.string.favorites_empty_subtitle),
            actionText = stringResource(R.string.favorites_empty_action),
            onAction = { }
        )
    }
}
