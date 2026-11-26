package ru.online06.shop.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SuggestionChip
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
import ru.online06.shop.AppConfig
import ru.online06.shop.R
import ru.online06.shop.ui.components.EditableSearchField
import ru.online06.shop.ui.components.EmptyState
import ru.online06.shop.ui.components.ErrorState
import ru.online06.shop.ui.components.LoadingState
import ru.online06.shop.ui.components.ProductGrid
import ru.online06.shop.ui.navigation.LocalAppSnackbar
import ru.online06.shop.ui.theme.Online06Theme
import ru.online06.shop.util.UiState

/**
 * ПОИСК.
 *
 * Пока поле пустое — показываем историю последних запросов и популярные подсказки.
 * После ввода — мгновенный поиск по названию, описанию и характеристикам
 * с состоянием «ничего не найдено».
 */
@Composable
fun SearchScreen(
    initialQuery: String,
    onOpenProduct: (String) -> Unit,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val query by viewModel.queryText.collectAsStateWithLifecycle()
    val snackbar = LocalAppSnackbar.current
    val context = LocalContext.current

    // Подставляем запрос из маршрута (чипсы, баннеры, «Все» из другой вкладки).
    LaunchedEffect(initialQuery) {
        if (initialQuery.isNotBlank()) viewModel.applyQuery(initialQuery)
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { resId -> snackbar.showSnackbar(context.getString(resId)) }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        EditableSearchField(
            value = query,
            onValueChange = viewModel::setQuery,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            autoFocus = true
        )

        when (val value = state) {
            is UiState.Loading -> LoadingState()

            is UiState.Error -> ErrorState(message = value.message, onRetry = { viewModel.setQuery(query) })

            is UiState.Empty -> EmptyState(
                title = stringResource(R.string.search_no_results),
                subtitle = stringResource(R.string.search_no_results_hint),
                actionText = null,
                onAction = null
            )

            is UiState.Success -> {
                if (!value.data.hasQuery) {
                    // Подсказки и история — в обычной Column, она короткая.
                    SuggestionsContent(
                        recentQueries = value.data.recentQueries,
                        onQuerySelected = viewModel::applyQuery,
                        onQueryRemoved = viewModel::removeRecent,
                        onHistoryCleared = viewModel::clearHistory
                    )
                } else if (value.data.noResults) {
                    EmptyState(
                        title = stringResource(R.string.search_no_results),
                        subtitle = stringResource(R.string.search_no_results_hint),
                        actionText = null,
                        onAction = null
                    )
                } else {
                    ResultsContent(
                        data = value.data,
                        onOpenProduct = onOpenProduct,
                        onProductOpened = viewModel::onProductOpened,
                        onAddToCart = viewModel.actions::addToCart,
                        onToggleFavorite = viewModel.actions::toggleFavorite
                    )
                }
            }
        }
    }
}

/** История и популярные запросы — показываются, когда поле пустое. */
@Composable
private fun SuggestionsContent(
    recentQueries: List<String>,
    onQuerySelected: (String) -> Unit,
    onQueryRemoved: (String) -> Unit,
    onHistoryCleared: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (recentQueries.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.search_history_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedButton(onClick = onHistoryCleared) {
                        Text(text = stringResource(R.string.search_history_clear))
                    }
                }
                recentQueries.forEach { recent ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onQuerySelected(recent) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = recent,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onQueryRemoved(recent) }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.search_history_remove),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = stringResource(R.string.search_start_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.search_suggestions_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(AppConfig.POPULAR_SEARCHES.size) { index ->
                    SuggestionChip(
                        onClick = { onQuerySelected(AppConfig.POPULAR_SEARCHES[index]) },
                        label = { Text(text = AppConfig.POPULAR_SEARCHES[index]) }
                    )
                }
            }
        }
    }
}

/** Найденные товары: счётчик + сетка по 2 в ряд. */
@Composable
private fun ResultsContent(
    data: SearchUiState,
    onOpenProduct: (String) -> Unit,
    onProductOpened: () -> Unit,
    onAddToCart: (ru.online06.shop.domain.model.Product) -> Unit,
    onToggleFavorite: (ru.online06.shop.domain.model.Product) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "counter") {
            Text(
                text = pluralStringResource(R.plurals.product_count, data.results.size, data.results.size),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
        item(key = "grid") {
            ProductGrid(
                products = data.results,
                favoriteIds = data.favoriteIds,
                onProductClick = { productId ->
                    onProductOpened()
                    onOpenProduct(productId)
                },
                onToggleFavorite = onToggleFavorite,
                onAddToCart = onAddToCart
            )
        }
    }
}

@Preview(showBackground = true, name = "Поиск — подсказки")
@Composable
private fun SearchSuggestionsPreview() {
    Online06Theme(darkTheme = false) {
        SuggestionsContent(
            recentQueries = listOf("шуруповёрт", "велосипед 20"),
            onQuerySelected = { },
            onQueryRemoved = { },
            onHistoryCleared = { }
        )
    }
}

@Preview(showBackground = true, name = "Поиск — ничего не найдено")
@Composable
private fun SearchNoResultsPreview() {
    Online06Theme(darkTheme = false) {
        EmptyState(
            title = stringResource(R.string.search_no_results),
            subtitle = stringResource(R.string.search_no_results_hint)
        )
    }
}
