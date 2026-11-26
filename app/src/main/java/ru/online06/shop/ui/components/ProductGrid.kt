package ru.online06.shop.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.online06.shop.domain.model.Product

/**
 * Сетка товаров по 2 в ряд.
 *
 * ВАЖНО: композабл не ленивый (обычный Column), поэтому его нужно класть
 * внутрь элемента внешнего LazyColumn — так скроллится сам список,
 * а вложенные скроллы не конфликтуют. Одна «страница» товара — 10–20 позиций,
 * такой вариант быстрее и проще, чем вложенная LazyVerticalGrid.
 *
 * Нечётное число товаров: последняя карточка добивается пустым местом,
 * чтобы ряд не растягивался на всю ширину.
 */
@Composable
fun ProductGrid(
    products: List<Product>,
    favoriteIds: Set<String>,
    onProductClick: (String) -> Unit,
    onToggleFavorite: (Product) -> Unit,
    onAddToCart: (Product) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        products.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { product ->
                    ProductGridCard(
                        product = product,
                        isFavorite = product.id in favoriteIds,
                        onProductClick = onProductClick,
                        onToggleFavorite = onToggleFavorite,
                        onAddToCart = onAddToCart,
                        modifier = Modifier.weight(1f)
                    )
                }
                // Добираем «дырку» в неполном ряду.
                if (row.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
