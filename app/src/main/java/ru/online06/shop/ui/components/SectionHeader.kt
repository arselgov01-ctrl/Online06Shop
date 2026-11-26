package ru.online06.shop.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.online06.shop.R
import ru.online06.shop.ui.theme.Online06Theme

/**
 * Заголовок блока на главной с кнопкой «Все».
 *
 * @param title название блока («Популярные товары», «Инструменты»)
 * @param onShowAll нажатие на «Все»; null — кнопка не показывается
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    onShowAll: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )

        if (onShowAll != null) {
            Text(
                text = stringResource(R.string.section_show_all),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(6.dp)
                    .clickable(onClick = onShowAll)
            )
        }
    }
}

@Preview(showBackground = true, name = "Заголовок блока")
@Composable
private fun SectionHeaderPreview() {
    Online06Theme(darkTheme = false) {
        SectionHeader(title = "Инструменты", onShowAll = { })
    }
}
