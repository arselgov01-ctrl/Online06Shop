package ru.online06.shop.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.online06.shop.R
import ru.online06.shop.ui.theme.Online06Theme
import ru.online06.shop.ui.theme.SearchFieldShape

/**
 * Поле поиска в двух вариантах.
 *
 * 1. SearchFieldPlaceholder — «мёртвая» строка на главной и в каталоге.
 *    Сделана Surface + Row, а не TextField, чтобы по нажатию не открывалась
 *    клавиатура и не дёргалась прокрутка: сразу уводит на вкладку «Поиск».
 *
 * 2. EditableSearchField — настоящее поле ввода на вкладке «Поиск»
 *    с мгновенным поиском и кнопкой очистки.
 */

/** Строка-плейсхолдер, которая только открывает поиск. */
@Composable
fun SearchFieldPlaceholder(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hint: String = stringResource(R.string.search_hint)
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable(onClick = onClick),
        shape = SearchFieldShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(start = 10.dp)
            )
        }
    }
}

/** Поле ввода запроса с мгновенной обратной связью. */
@Composable
fun EditableSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    hint: String = stringResource(R.string.search_hint),
    autoFocus: Boolean = false
) {
    val focusRequester = remember { FocusRequester() }

    // Открываем вкладку «Поиск» с уже готовой клавиатурой — как в Ozon.
    LaunchedEffect(autoFocus) {
        if (autoFocus) focusRequester.requestFocus()
    }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .focusRequester(focusRequester),
        shape = SearchFieldShape,
        singleLine = true,
        placeholder = {
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.search_clear),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface
        )
    )
}

@Preview(showBackground = true, name = "Строка поиска (плейсхолдер)")
@Composable
private fun SearchFieldPlaceholderPreview() {
    Online06Theme(darkTheme = false) {
        Box(modifier = Modifier.padding(16.dp)) {
            SearchFieldPlaceholder(onClick = { })
        }
    }
}

@Preview(showBackground = true, name = "Поле ввода поиска")
@Composable
private fun EditableSearchFieldPreview() {
    Online06Theme(darkTheme = false) {
        Box(modifier = Modifier.padding(16.dp)) {
            EditableSearchField(value = "шуруповёрт", onValueChange = { })
        }
    }
}
