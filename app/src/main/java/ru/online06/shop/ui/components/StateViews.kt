package ru.online06.shop.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.online06.shop.R
import ru.online06.shop.ui.theme.Online06Theme

/*
 * Единый вид состояний экрана: загрузка, пусто, ошибка.
 * Используются на всех экранах, поэтому приложение ощущается цельным.
 */

/** Крутящийся индикатор по центру свободного места. */
@Composable
fun LoadingState(
    modifier: Modifier = Modifier,
    text: String = stringResource(R.string.common_loading)
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CircularProgressIndicator()
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Пустое состояние: нет товаров, пустая корзина, поиск без результатов.
 *
 * @param title главный текст («В корзине пусто»)
 * @param subtitle пояснение, что делать
 * @param actionText подпись кнопки (null — без кнопки)
 * @param onAction нажатие кнопки
 */
@Composable
fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    Box(modifier = modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Inbox,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(56.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (actionText != null && onAction != null) {
                Button(onClick = onAction, modifier = Modifier.padding(top = 6.dp)) {
                    Text(text = actionText)
                }
            }
        }
    }
}

/**
 * Ошибка загрузки: понятный текст + кнопка «Повторить».
 * Никогда не показываем пользователю stack trace.
 */
@Composable
fun ErrorState(
    message: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null
) {
    Box(modifier = modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(56.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (onRetry != null) {
                OutlinedButton(onClick = onRetry, modifier = Modifier.padding(top = 6.dp)) {
                    Text(text = stringResource(R.string.common_retry))
                }
            }
        }
    }
}

/** Компактная полоса ошибки — для блоков внутри экрана (не на весь экран). */
@Composable
fun InlineError(message: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center
        )
    }
}

@Preview(showBackground = true, name = "Пустое состояние")
@Composable
private fun EmptyStatePreview() {
    Online06Theme(darkTheme = false) {
        EmptyState(
            title = "В корзине пусто",
            subtitle = "Выберите товары в каталоге — доставим по Ингушетии",
            actionText = "Перейти в каталог",
            onAction = { }
        )
    }
}

@Preview(showBackground = true, name = "Ошибка")
@Composable
private fun ErrorStatePreview() {
    Online06Theme(darkTheme = false) {
        ErrorState(message = "Не удалось загрузить каталог", onRetry = { })
    }
}
