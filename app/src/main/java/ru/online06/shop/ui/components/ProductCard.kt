package ru.online06.shop.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.online06.shop.domain.model.Availability
import ru.online06.shop.domain.model.Product
import ru.online06.shop.ui.theme.Online06Theme
import ru.online06.shop.ui.theme.ProductCardShape
import ru.online06.shop.ui.theme.extended

/* ---------------------------------------------------------------------
 * Две карточки товара:
 *  - ProductGridCard — сетка по 2 в ряд (главная, каталог, избранное);
 *  - ProductRowCard  — узкая для горизонтальной прокрутки по категориям.
 * Обе показывают фото, название, цены, сердечко и кнопку «В корзину».
 * ------------------------------------------------------------------- */

/**
 * Карточка товара для сетки (2 в ряд).
 *
 * @param isFavorite       товар уже в избранном — сердечко «залито»
 * @param onProductClick   открыть карточку товара
 * @param onToggleFavorite добавить/убрать из избранного
 * @param onAddToCart      добавить в корзину (1 штука)
 */
@Composable
fun ProductGridCard(
    product: Product,
    isFavorite: Boolean,
    onProductClick: (String) -> Unit,
    onToggleFavorite: (Product) -> Unit,
    onAddToCart: (Product) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onProductClick(product.id) },
        shape = ProductCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            // --- Фото с бейджами -----------------------------------------
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp)
                    )
            ) {
                ProductImage(
                    image = product.previewImage,
                    contentDescription = product.name,
                    modifier = Modifier.fillMaxSize()
                )

                if (product.hasDiscount) {
                    DiscountBadge(
                        discountPercent = product.discountPercent,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    )
                }

                FavoriteButton(
                    isFavorite = isFavorite,
                    onClick = { onToggleFavorite(product) },
                    modifier = Modifier.align(Alignment.TopEnd)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // --- Название -------------------------------------------------
            Text(
                text = product.name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = availabilityLabel(product),
                style = MaterialTheme.typography.labelSmall,
                color = availabilityColor(product)
            )

            Spacer(modifier = Modifier.height(6.dp))

            // --- Цены -----------------------------------------------------
            PriceText(
                price = product.price,
                oldPrice = product.oldPrice,
                showDiscountBadge = false,
                priceStyle = MaterialTheme.typography.titleLarge
            )

            Spacer(modifier = Modifier.height(8.dp))

            AddToCartButton(
                enabled = product.canBeOrdered,
                onClick = { onAddToCart(product) }
            )
        }
    }
}

/**
 * Узкая карточка товара для горизонтальной прокрутки.
 * Ширина задаётся снаружи (родитель), поэтому один компонент
 * работает и в блоках главной, и в результатах поиска.
 */
@Composable
fun ProductRowCard(
    product: Product,
    isFavorite: Boolean,
    onProductClick: (String) -> Unit,
    onToggleFavorite: (Product) -> Unit,
    onAddToCart: (Product) -> Unit,
    modifier: Modifier = Modifier,
    width: androidx.compose.ui.unit.Dp = 150.dp
) {
    Card(
        modifier = modifier
            .width(width)
            .clickable { onProductClick(product.id) },
        shape = ProductCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp)
                    )
            ) {
                ProductImage(
                    image = product.previewImage,
                    contentDescription = product.name,
                    modifier = Modifier.fillMaxSize()
                )

                if (product.hasDiscount) {
                    DiscountBadge(
                        discountPercent = product.discountPercent,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    )
                }

                FavoriteButton(
                    isFavorite = isFavorite,
                    onClick = { onToggleFavorite(product) },
                    modifier = Modifier.align(Alignment.TopEnd)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = product.name,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            PriceText(
                price = product.price,
                oldPrice = product.oldPrice,
                priceStyle = MaterialTheme.typography.titleMedium
            )

            Spacer(modifier = Modifier.height(8.dp))

            AddToCartButton(
                enabled = product.canBeOrdered,
                onClick = { onAddToCart(product) }
            )
        }
    }
}

/** Сердечко избранного. Кликабельная область 40×40 — пальцем попасть легко. */
@Composable
fun FavoriteButton(
    isFavorite: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
    ) {
        IconButton(onClick = onClick, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = if (isFavorite) {
                    "Убрать из избранного"
                } else {
                    "Добавить в избранное"
                },
                tint = if (isFavorite) MaterialTheme.extended.price else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** Кнопка «В корзину»: фуксия, отключена у товара без остатка. */
@Composable
fun AddToCartButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().height(38.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.extended.price,
            contentColor = Color.White,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.ShoppingCart,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label ?: if (enabled) "В корзину" else "Нет в наличии",
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1
        )
    }
}

/** Текст наличия: «В наличии: 12 шт.», «Осталось мало», «Нет в наличии». */
@Composable
private fun availabilityLabel(product: Product): String = when (product.availability) {
    Availability.IN_STOCK -> "В наличии: ${product.stock} шт."
    Availability.LOW -> "Осталось мало: ${product.stock} шт."
    Availability.OUT_OF_STOCK -> "Нет в наличии"
}

@Composable
private fun availabilityColor(product: Product): Color = when (product.availability) {
    Availability.IN_STOCK -> MaterialTheme.extended.inStock
    Availability.LOW -> MaterialTheme.extended.lowStock
    Availability.OUT_OF_STOCK -> MaterialTheme.extended.outOfStock
}

/* ----------------------------- Превью ----------------------------- */

private val demoProduct = Product(
    id = "t01",
    name = "Шуруповёрт «МастерПро» 18 В, 2 аккумулятора",
    categorySlug = "tools",
    price = 7990,
    oldPrice = 9490,
    images = listOf("res:img_tools"),
    stock = 12,
    isPopular = true
)

@Preview(showBackground = true, name = "Карточка в сетке")
@Composable
private fun ProductGridCardPreview() {
    Online06Theme(darkTheme = false) {
        ProductGridCard(
            product = demoProduct,
            isFavorite = false,
            onProductClick = { },
            onToggleFavorite = { },
            onAddToCart = { },
            modifier = Modifier.width(180.dp)
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF121417, name = "Карточка, тёмная тема")
@Composable
private fun ProductGridCardDarkPreview() {
    Online06Theme(darkTheme = true) {
        ProductGridCard(
            product = demoProduct.copy(stock = 0, oldPrice = null),
            isFavorite = true,
            onProductClick = { },
            onToggleFavorite = { },
            onAddToCart = { },
            modifier = Modifier.width(180.dp)
        )
    }
}

@Preview(showBackground = true, name = "Карточка для горизонтального ряда")
@Composable
private fun ProductRowCardPreview() {
    Online06Theme(darkTheme = false) {
        ProductRowCard(
            product = demoProduct,
            isFavorite = false,
            onProductClick = { },
            onToggleFavorite = { },
            onAddToCart = { }
        )
    }
}
