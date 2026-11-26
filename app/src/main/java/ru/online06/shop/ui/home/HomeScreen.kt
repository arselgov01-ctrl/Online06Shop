package ru.online06.shop.ui.home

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.online06.shop.AppConfig
import ru.online06.shop.R
import ru.online06.shop.domain.model.Product
import ru.online06.shop.ui.components.BannerCarousel
import ru.online06.shop.ui.components.EmptyState
import ru.online06.shop.ui.components.ErrorState
import ru.online06.shop.ui.components.LoadingState
import ru.online06.shop.ui.components.ProductGrid
import ru.online06.shop.ui.components.ProductRowCard
import ru.online06.shop.ui.components.SearchFieldPlaceholder
import ru.online06.shop.ui.components.SectionHeader
import ru.online06.shop.ui.navigation.LocalAppSnackbar
import ru.online06.shop.ui.theme.Online06Theme
import ru.online06.shop.ui.theme.extended
import ru.online06.shop.util.UiState

/**
 * ГЛАВНАЯ.
 *
 * Сверху вниз:
 *  1. шапка с логотипом «06» и названием магазина;
 *  2. строка поиска (нажатие открывает вкладку «Поиск»);
 *  3. карусель баннеров с автопрокруткой;
 *  4. популярные запросы (чипсы → поиск);
 *  5. «Популярные товары» — сетка по 2 в ряд;
 *  6. по блоку на каждую категорию с горизонтальной прокруткой.
 */
@Composable
fun HomeScreen(
    onOpenSearch: (String) -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenProduct: (String) -> Unit,
    onOpenCatalog: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = LocalAppSnackbar.current
    val context = LocalContext.current
    
    // Сообщения «товар добавлен в корзину» и подобные.
    LaunchedEffect(Unit) {
        viewModel.messages.collect { resId ->
            snackbar.showSnackbar(context.getString(resId))
        }
    }

    when (val value = state) {
        is UiState.Loading -> LoadingState()

        is UiState.Error -> ErrorState(
            message = value.message,
            onRetry = viewModel::retry
        )

        is UiState.Empty -> EmptyState(
            title = stringResource(R.string.home_empty_title),
            subtitle = stringResource(R.string.home_empty_subtitle),
            actionText = stringResource(R.string.home_empty_action),
            onAction = onOpenCatalog
        )

        is UiState.Success -> HomeContent(
            data = value.data,
            onOpenSearch = onOpenSearch,
            onOpenCategory = onOpenCategory,
            onOpenProduct = onOpenProduct,
            onAddToCart = viewModel.actions::addToCart,
            onToggleFavorite = viewModel.actions::toggleFavorite
        )
    }
}

@Composable
private fun HomeContent(
    data: HomeUiState,
    onOpenSearch: (String) -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenProduct: (String) -> Unit,
    onAddToCart: (Product) -> Unit,
    onToggleFavorite: (Product) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // --- Шапка ---------------------------------------------------------
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ShopHeader()
                SearchFieldPlaceholder(
                    onClick = { onOpenSearch("") },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // --- Баннеры -------------------------------------------------------
        item(key = "banners") {
            BannerCarousel(
                banners = AppConfig.banners,
                onBannerClick = { banner ->
                    val productId = banner.productId
                    val categorySlug = banner.categorySlug
                    when {
                        productId != null -> onOpenProduct(productId)
                        categorySlug != null -> onOpenCategory(categorySlug)
                    }
                }
            )
        }

        // --- Популярные запросы --------------------------------------------
        item(key = "queries") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = stringResource(R.string.section_popular_queries))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(AppConfig.POPULAR_SEARCHES.size) { index ->
                        val query = AppConfig.POPULAR_SEARCHES[index]
                        SuggestionChip(
                            onClick = { onOpenSearch(query) },
                            label = { Text(text = query) },
                            colors = SuggestionChipDefaults.suggestionChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                labelColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                }
            }
        }

        // --- Популярные товары (сетка по 2 в ряд) --------------------------
        if (data.popular.isNotEmpty()) {
            item(key = "popular") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = stringResource(R.string.section_popular_title))
                    ProductGrid(
                        products = data.popular,
                        favoriteIds = data.favoriteIds,
                        onProductClick = onOpenProduct,
                        onToggleFavorite = onToggleFavorite,
                        onAddToCart = onAddToCart
                    )
                }
            }
        }

        // --- Блоки по категориям -------------------------------------------
        data.sections.forEach { section ->
            item(key = "section_${section.category.slug}") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = section.category.title,
                        onShowAll = { onOpenCategory(section.category.slug) }
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(section.products.size) { index ->
                            val product = section.products[index]
                            ProductRowCard(
                                product = product,
                                isFavorite = product.id in data.favoriteIds,
                                onProductClick = onOpenProduct,
                                onToggleFavorite = onToggleFavorite,
                                onAddToCart = onAddToCart
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Шапка: зелёный квадрат с «06», название и подзаголовок магазина. */
@Composable
private fun ShopHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(46.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "06",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
        Column {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.extended.discountBadge.copy(alpha = 0.12f)
        ) {
            Text(
                text = stringResource(R.string.home_region_badge),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.extended.discountBadge,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Preview(showBackground = true, name = "Главная — состояния")
@Composable
private fun HomeStatesPreview() {
    Online06Theme(darkTheme = false) {
        Column(modifier = Modifier.height(420.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface { ShopHeader() }
            SearchFieldPlaceholder(onClick = { }, modifier = Modifier.padding(horizontal = 16.dp))
        }
    }
}

@Preview(showBackground = true, name = "Главная — пустой каталог")
@Composable
private fun HomeEmptyPreview() {
    Online06Theme(darkTheme = false) {
        EmptyState(
            title = stringResource(R.string.home_empty_title),
            subtitle = stringResource(R.string.home_empty_subtitle),
            actionText = stringResource(R.string.home_empty_action),
            onAction = { }
        )
    }
}
