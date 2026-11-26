package ru.online06.shop.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.online06.shop.R
import ru.online06.shop.ui.theme.BadgeShape
import ru.online06.shop.ui.theme.Online06Theme
import ru.online06.shop.ui.theme.PriceStyle
import ru.online06.shop.ui.theme.extended
import ru.online06.shop.util.toPrice

/**
 * Цена товара: крупная текущая + зачёркнутая старая + бейдж скидки.
 *
 * Используется везде, где есть цена: карточки, корзина, история заказов.
 * Цвета берутся из темы — при смене палитры компонент меняется сам.
 *
 * @param price             текущая цена, ₽
 * @param oldPrice          старая цена (null — не показывать)
 * @param showDiscountBadge показывать ли бейдж «−12%»
 */
@Composable
fun PriceText(
    price: Long,
    oldPrice: Long? = null,
    modifier: Modifier = Modifier,
    priceStyle: TextStyle = PriceStyle,
    showDiscountBadge: Boolean = false,
    oldPriceStyle: TextStyle = MaterialTheme.typography.bodySmall
) {
    val hasDiscount = oldPrice != null && oldPrice > price

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = price.toPrice(),
            style = priceStyle,
            color = MaterialTheme.extended.price,
            maxLines = 1
        )

        if (hasDiscount) {
            Text(
                text = oldPrice.toPrice(),
                style = oldPriceStyle,
                color = MaterialTheme.extended.oldPrice,
                textDecoration = TextDecoration.LineThrough,
                maxLines = 1
            )
        }

        if (showDiscountBadge && hasDiscount && oldPrice != null) {
            val percent = (((oldPrice - price) * 100) / oldPrice).toInt()
            DiscountBadge(discountPercent = percent)
        }
    }
}

/** Яркий бейдж скидки «−12%». */
@Composable
fun DiscountBadge(
    discountPercent: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = BadgeShape,
        color = MaterialTheme.extended.discountBadge,
        contentColor = Color.White
    ) {
        Text(
            text = stringResource(R.string.discount_percent, discountPercent),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Preview(showBackground = true, name = "Цена со скидкой")
@Composable
private fun PriceTextPreview() {
    Online06Theme(darkTheme = false) {
        PriceText(price = 7990L, oldPrice = 9490L, showDiscountBadge = true)
    }
}

@Preview(showBackground = true, name = "Цена без скидки")
@Composable
private fun PriceTextNoDiscountPreview() {
    Online06Theme(darkTheme = false) {
        PriceText(price = 2490L)
    }
}
