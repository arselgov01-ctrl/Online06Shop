package ru.online06.shop.ui.catalog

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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.online06.shop.R
import ru.online06.shop.domain.model.Product
import ru.online06.shop.ui.components.EmptyState
import ru.online06.shop.ui.components.ErrorState
import ru.online06.shop.ui.components.LoadingState
import ru.online06.shop.ui.components.ProductGrid
import ru.online06.shop.ui.navigation.LocalAppSnackbar
import ru.online06.shop.ui.theme.Online06Theme
import ru.online06.shop.util.UiState
import ru.online06.shop.util.toPrice

/**
 * ТОВАРЫ КАТЕГОРИИ.
 *
 * Сверху: кнопка «назад», название категории, счётчик товаров.
 * Ниже: сортировка (популярные, цена ↑, цена ↓) и фильтр по цене (слайдер).
 * Дальше — сетка товаров по 2 в ряд.
 */
@Composable
fun CategoryScreen(
    categorySlug: String,
    onBack: () -> Unit,
    onOpenProduct: (String) -> Unit,
    viewModel: CategoryViewModel = hiltViewModel()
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

        is UiState.Empty -> EmptyState(
            title = stringResource(R.string.category_empty_title),
            subtitle = stringResource(R.string.category_empty_subtitle),
            actionText = stringResource(R.string.common_back),
            onAction = onBack
        )

        is UiState.Success -> CategoryContent(
            data = value.data,
            onBack = onBack,
            onOpenProduct = onOpenProduct,
            onSortChanged = viewModel::setSort,
            onPriceRangeChanged = viewModel::setPriceRange,
            onResetPriceFilter = viewModel::resetPriceFilter,
            onAddToCart = viewModel.actions::addToCart,
            onToggleFavorite = viewModel.actions::toggleFavorite
        )
    }
}

@Composable
private fun CategoryContent(
    data: CategoryUiState,
    onBack: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onSortChanged: (SortOption) -> Unit,
    onPriceRangeChanged: (ClosedFloatingPointRange<Float>?) -> Unit,
    onResetPriceFilter: () -> Unit,
    onAddToCart: (Product) -> Unit,
    onToggleFavorite: (Product) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // --- Шапка с кнопкой «назад» ---------------------------------------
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
                        text = data.category?.title ?: stringResource(R.string.nav_catalog),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = pluralStringResource(R.plurals.product_count, data.totalCount, data.totalCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // --- Сортировка ----------------------------------------------------
        item(key = "sort") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.Start),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SortOption.entries.forEach { option ->
                    FilterChip(
                        selected = data.sort == option,
                        onClick = { onSortChanged(option) },
                        label = { Text(text = stringResource(option.labelRes)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }
        }

        // --- Фильтр по цене ------------------------------------------------
        item(key = "price_filter") {
            PriceFilter(
                bounds = data.priceBounds,
                selected = data.selectedPriceRange,
                active = data.priceFilterActive,
                onRangeChanged = onPriceRangeChanged,
                onReset = onResetPriceFilter
            )
        }

        // --- Товары --------------------------------------------------------
        if (data.products.isEmpty()) {
            item(key = "filtered_empty") {
                EmptyState(
                    title = stringResource(R.string.category_filter_no_results),
                    subtitle = stringResource(R.string.category_filter_no_results_hint),
                    actionText = stringResource(R.string.category_filter_reset),
                    onAction = onResetPriceFilter
                )
            }
        } else {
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
}

/** Слайдер фильтра по цене с подписями «от … до …» и кнопкой сброса. */
@Composable
private fun PriceFilter(
    bounds: ClosedFloatingPointRange<Float>,
    selected: ClosedFloatingPointRange<Float>,
    active: Boolean,
    onRangeChanged: (ClosedFloatingPointRange<Float>?) -> Unit,
    onReset: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.category_filter_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (active) {
                OutlinedButton(onClick = onReset, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                    Text(text = stringResource(R.string.category_filter_reset), style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        RangeSlider(
            value = selected,
            onValueChange = onRangeChanged,
            valueRange = bounds,
            // Шаг 100 ₽ — фильтр не «дрожит» под пальцем.
            steps = ((bounds.endInclusive - bounds.start) / 100f).toInt().coerceAtMost(200)
        )

        Text(
            text = stringResource(
                R.string.category_filter_values,
                CategoryViewModel.roundUp(selected.start).toPrice(),
                CategoryViewModel.roundDown(selected.endInclusive).toPrice()
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Preview(showBackground = true, name = "Сортировка и фильтр")
@Composable
private fun CategoryControlsPreview() {
    Online06Theme(darkTheme = false) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SortOption.entries.forEach { option ->
                    FilterChip(
                        selected = option == SortOption.PRICE_ASC,
                        onClick = { },
                        label = { Text(text = stringResource(option.labelRes)) }
                    )
                }
            }
            PriceFilter(
                bounds = 1690f..32900f,
                selected = 1690f..12000f,
                active = true,
                onRangeChanged = { },
                onReset = { }
            )
        }
    }
}