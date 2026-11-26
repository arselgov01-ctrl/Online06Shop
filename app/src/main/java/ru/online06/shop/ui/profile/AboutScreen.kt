package ru.online06.shop.ui.profile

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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.online06.shop.AppConfig
import ru.online06.shop.BuildConfig
import ru.online06.shop.R
import ru.online06.shop.ui.theme.Online06Theme
import ru.online06.shop.ui.theme.ProductCardShape

/**
 * О ПРИЛОЖЕНИИ.
 *
 * Контакты магазина, адрес склада, часы работы и важная пометка:
 * персональные данные хранятся только на телефоне и никуда не отправляются,
 * пока клиент сам не напишет менеджеру.
 */
@Composable
fun AboutScreen(onBack: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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
                Text(
                    text = stringResource(R.string.about_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }

        item(key = "about_shop") {
            InfoCard(title = AppConfig.SHOP_NAME, lines = listOf(AppConfig.SHOP_TAGLINE, AppConfig.SHOP_REGION))
        }

        item(key = "contacts") {
            InfoCard(
                title = stringResource(R.string.profile_contacts_title),
                lines = listOf(
                    AppConfig.SHOP_PHONE,
                    AppConfig.SHOP_EMAIL,
                    AppConfig.SHOP_SITE,
                    AppConfig.MANAGER_WHATSAPP_PHONE
                )
            )
        }

        item(key = "warehouse") {
            InfoCard(
                title = stringResource(R.string.about_warehouse_title),
                lines = listOf(
                    AppConfig.WAREHOUSE_ADDRESS,
                    stringResource(R.string.profile_hours, AppConfig.WAREHOUSE_HOURS),
                    stringResource(R.string.profile_delivery_cities, AppConfig.DELIVERY_CITY),
                    AppConfig.PICKUP_HINT
                )
            )
        }

        item(key = "privacy") {
            InfoCard(
                title = stringResource(R.string.about_privacy_title),
                lines = listOf(
                    stringResource(R.string.about_privacy_line_1),
                    stringResource(R.string.about_privacy_line_2),
                    stringResource(R.string.about_privacy_line_3)
                )
            )
        }

        item(key = "version") {
            Text(
                text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

/** Карточка «заголовок + строки». */
@Composable
private fun InfoCard(title: String, lines: List<String>) {
    Surface(
        shape = ProductCardShape,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            lines.forEach { line ->
                if (line.isNotBlank()) {
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "О приложении")
@Composable
private fun AboutScreenPreview() {
    Online06Theme(darkTheme = false) {
        InfoCard(
            title = stringResource(R.string.about_warehouse_title),
            lines = listOf(
                AppConfig.WAREHOUSE_ADDRESS,
                stringResource(R.string.profile_hours, AppConfig.WAREHOUSE_HOURS)
            )
        )
    }
}
