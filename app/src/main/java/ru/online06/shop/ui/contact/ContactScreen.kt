package ru.online06.shop.ui.contact

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import ru.online06.shop.R
import ru.online06.shop.domain.model.PreferredMessenger
import ru.online06.shop.ui.components.ErrorState
import ru.online06.shop.ui.components.LoadingState
import ru.online06.shop.ui.navigation.LocalAppSnackbar
import ru.online06.shop.ui.theme.Online06Theme
import ru.online06.shop.ui.theme.ProductCardShape
import ru.online06.shop.util.MessengerSender
import ru.online06.shop.util.SendResult
import ru.online06.shop.util.UiState

/**
 * СВЯЗЬ С МЕНЕДЖЕРОМ.
 *
 * Показывает готовый текст (вопрос по товару / заказ / общий вопрос),
 * предлагает выбрать мессенджер — WhatsApp, Telegram или Max — и отправляет.
 *
 * Поведение мессенджеров:
 *  - WhatsApp: текст уходит прямо в ссылке, ничего копировать не нужно;
 *  - Telegram и Max: текст копируется в буфер обмена, приложение открывается,
 *    клиенту показывается подсказка «вставьте текст в чат»;
 *  - если приложения нет — ссылка открывается в браузере.
 *
 * Выбранный мессенджер запоминается и подставляется в следующий раз.
 */
@Composable
fun ContactScreen(
    onBack: () -> Unit,
    viewModel: ContactViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = LocalAppSnackbar.current
    val context = LocalContext.current

    val scope = rememberCoroutineScope()

    // Показывает подсказку по результату отправки.
    fun showResult(result: SendResult) {
        val resId = when (result) {
            SendResult.OPENED -> R.string.contact_whatsapp_opened
            SendResult.COPIED_AND_OPENED -> R.string.contact_copied_hint
            SendResult.OPENED_IN_BROWSER -> R.string.contact_browser_opened
            SendResult.FAILED -> R.string.contact_failed
        }
        scope.launch { snackbar.showSnackbar(context.getString(resId)) }
    }

    when (val value = state) {
        is UiState.Loading -> LoadingState()

        is UiState.Error -> ErrorState(message = value.message)

        is UiState.Empty -> Unit // данных нет — ничего не показываем

        is UiState.Success -> ContactContent(
            data = value.data,
            onBack = onBack,
            onMessengerSelected = viewModel::selectMessenger,
            onSend = { messenger, text -> showResult(MessengerSender.send(context, messenger, text)) }
        )
    }
}

@Composable
private fun ContactContent(
    data: ContactUiState,
    onBack: () -> Unit,
    onMessengerSelected: (PreferredMessenger) -> Unit,
    onSend: (PreferredMessenger, String) -> Unit
) {
    val context = LocalContext.current

    // Текст сообщения строится здесь: строковые ресурсы доступны в композабле.
    val message = when (val subject = data.subject) {
        is ContactSubject.ProductQuestion -> productQuestion(subject.product)
        is ContactSubject.OrderRequest -> orderMessage(subject.order)
        ContactSubject.General -> generalQuestion()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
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
                    text = stringResource(R.string.contact_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }

        // --- Предпросмотр того, что уйдёт менеджеру -------------------------
        item(key = "preview") {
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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.contact_preview_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .heightIn(max = 240.dp)
                                .padding(12.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.contact_preview_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // --- Выбор мессенджера ---------------------------------------------
        item(key = "messenger") {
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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.contact_messenger_title),
                        style = MaterialTheme.typography.titleMedium
                    )

                    MessengerOption(
                        title = stringResource(R.string.contact_messenger_whatsapp),
                        subtitle = stringResource(R.string.contact_messenger_whatsapp_hint),
                        selected = data.messenger == PreferredMessenger.WHATSAPP,
                        onClick = { onMessengerSelected(PreferredMessenger.WHATSAPP) }
                    )
                    MessengerOption(
                        title = stringResource(R.string.contact_messenger_telegram),
                        subtitle = stringResource(R.string.contact_messenger_telegram_hint),
                        selected = data.messenger == PreferredMessenger.TELEGRAM,
                        onClick = { onMessengerSelected(PreferredMessenger.TELEGRAM) }
                    )
                    MessengerOption(
                        title = stringResource(R.string.contact_messenger_max),
                        subtitle = stringResource(R.string.contact_messenger_max_hint),
                        selected = data.messenger == PreferredMessenger.MAX,
                        onClick = { onMessengerSelected(PreferredMessenger.MAX) }
                    )

                    Text(
                        text = stringResource(R.string.contact_messenger_remembered),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // --- Кнопка отправки ------------------------------------------------
        item(key = "send") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onSend(data.messenger, message) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Text(text = stringResource(R.string.contact_send), style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = { MessengerSender.copyToClipboard(context, message) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(text = stringResource(R.string.contact_copy))
                }
            }
        }
    }
}

/** Строка выбора мессенджера с радиокнопкой. */
@Composable
private fun MessengerOption(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(selected = selected, onClick = onClick)
            Column(modifier = Modifier.padding(start = 4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "Выбор мессенджера")
@Composable
private fun MessengerOptionPreview() {
    Online06Theme(darkTheme = false) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
            MessengerOption(
                title = stringResource(R.string.contact_messenger_whatsapp),
                subtitle = stringResource(R.string.contact_messenger_whatsapp_hint),
                selected = true,
                onClick = { }
            )
            MessengerOption(
                title = stringResource(R.string.contact_messenger_telegram),
                subtitle = stringResource(R.string.contact_messenger_telegram_hint),
                selected = false,
                onClick = { }
            )
        }
    }
}