package ru.online06.shop.ui.catalog

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.online06.shop.R
import ru.online06.shop.domain.model.Category
import ru.online06.shop.ui.components.EmptyState
import ru.online06.shop.ui.components.ErrorState
import ru.online06.shop.ui.components.LoadingState
import ru.online06.shop.ui.components.SearchFieldPlaceholder
import ru.online06.shop.ui.theme.Online06Theme
import ru.online06.shop.ui.theme.ProductCardShape
import ru.online06.shop.util.UiState

/**
 * КАТАЛОГ: список категорий с иконками.
 * Нажатие открывает список товаров категории с сортировкой и фильтром по цене.
 */
@Composable
fun CatalogScreen(
    onOpenCategory: (String) -> Unit,
    onOpenSearch: (String) -> Unit,
    viewModel: CatalogViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = stringResource(R.string.nav_catalog),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )

        SearchFieldPlaceholder(
            onClick = { onOpenSearch("") },
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        when (val value = state) {
            is UiState.Loading -> LoadingState()

            is UiState.Error -> ErrorState(message = value.message)

            is UiState.Empty -> EmptyState(
                title = stringResource(R.string.catalog_empty_title),
                subtitle = stringResource(R.string.catalog_empty_subtitle)
            )

            is UiState.Success -> CategoryList(
                categories = value.data,
                onOpenCategory = onOpenCategory
            )
        }
    }
}

/** Нажатие на строку поиска в каталоге не должно открывать пустой товар — уводим на поиск. */
@Composable
private fun CategoryList(
    categories: List<Category>,
    onOpenCategory: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(categories.size) { index ->
            CategoryRow(category = categories[index], onClick = { onOpenCategory(categories[index].slug) })
        }
    }
}

/** Строка категории: иконка в цветном квадрате, название, описание, количество товаров. */
@Composable
private fun CategoryRow(category: Category, onClick: () -> Unit) {
    Card(
        shape = ProductCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = category.icon(),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = category.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (category.shortDescription.isNotBlank()) {
                    Text(
                        text = category.shortDescription,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = pluralStringResource(R.plurals.product_count, category.productCount, category.productCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Preview(showBackground = true, name = "Строка категории")
@Composable
private fun CategoryRowPreview() {
    Online06Theme(darkTheme = false) {
        CategoryRow(
            category = Category(
                slug = "tools",
                title = "Строительный инструмент",
                shortDescription = "Шуруповёрты, перфораторы, наборы",
                productCount = 5
            ),
            onClick = { }
        )
    }
}

@Preview(showBackground = true, name = "Каталог — ошибка")
@Composable
private fun CatalogErrorPreview() {
    Online06Theme(darkTheme = false) {
        ErrorState(message = stringResource(R.string.common_error_unknown), onRetry = { })
    }
}


