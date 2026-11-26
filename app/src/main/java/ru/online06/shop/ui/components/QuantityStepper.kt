package ru.online06.shop.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.online06.shop.ui.theme.Online06Theme

/**
 * Счётчик количества «− 1 +».
 *
 * Используется в карточке товара (выбор количества) и в корзине.
 * Кнопки блокируются на границах: ниже 1 и выше [max] нельзя.
 *
 * @param quantity текущее количество
 * @param max      максимум (остаток на складе)
 * @param onIncrease нажатие «+»
 * @param onDecrease нажатие «−»
 */
@Composable
fun QuantityStepper(
    quantity: Int,
    max: Int,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit,
    modifier: Modifier = Modifier,
    min: Int = 1,
    /** false — весь счётчик серый и не нажимается (товара нет в наличии). */
    enabled: Boolean = true
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FilledIconButton(
            onClick = onDecrease,
            enabled = enabled && quantity > min,
            modifier = Modifier.size(38.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurface
            )
        ) {
            Icon(imageVector = Icons.Filled.Remove, contentDescription = "Уменьшить количество")
        }

        Text(
            text = quantity.toString(),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        FilledIconButton(
            onClick = onIncrease,
            enabled = quantity < max,
            modifier = Modifier.size(38.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurface
            )
        ) {
            Icon(imageVector = Icons.Filled.Add, contentDescription = "Увеличить количество")
        }
    }
}

@Preview(showBackground = true, name = "Счётчик количества")
@Composable
private fun QuantityStepperPreview() {
    Online06Theme(darkTheme = false) {
        QuantityStepper(quantity = 2, max = 12, onIncrease = { }, onDecrease = { })
    }
}
