package ru.online06.shop.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.online06.shop.ui.theme.Online06Theme
import ru.online06.shop.ui.theme.extended
import ru.online06.shop.util.toPrice

/**
 * Одна строка итога: «Доставка» — «199 ₽».
 * Вариант [strong] используется для строки «Итого».
 */
@Composable
fun SummaryRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    strong: Boolean = false,
    valueColor: androidx.compose.ui.graphics.Color? = null
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (strong) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (strong) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
            color = valueColor ?: MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * Блок разбивки суммы: товары, доставка, итог и подсказка о бесплатной доставке.
 *
 * @param itemsTotal сумма товаров
 * @param deliveryCost стоимость доставки
 * @param total итог к оплате
 * @param untilFreeDelivery сколько не хватает до бесплатной доставки (null — не показывать)
 */
@Composable
fun OrderSummary(
    itemsTotal: Long,
    deliveryCost: Long,
    total: Long,
    modifier: Modifier = Modifier,
    itemsLabel: String = "Товары",
    deliveryLabel: String = "Доставка",
    freeDeliveryLabel: String = "Бесплатно",
    totalLabel: String = "Итого",
    hint: String? = null
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        SummaryRow(label = itemsLabel, value = itemsTotal.toPrice())

        SummaryRow(
            label = deliveryLabel,
            value = if (deliveryCost == 0L) freeDeliveryLabel else deliveryCost.toPrice(),
            valueColor = if (deliveryCost == 0L) {
                MaterialTheme.extended.inStock
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )

        SummaryRow(label = totalLabel, value = total.toPrice(), strong = true, valueColor = MaterialTheme.extended.price)

        if (!hint.isNullOrBlank()) {
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Preview(showBackground = true, name = "Разбивка суммы")
@Composable
private fun OrderSummaryPreview() {
    Online06Theme(darkTheme = false) {
        OrderSummary(
            itemsTotal = 11_970,
            deliveryCost = 199,
            total = 12_169,
            hint = "До бесплатной доставки: 3 030 ₽"
        )
    }
}
