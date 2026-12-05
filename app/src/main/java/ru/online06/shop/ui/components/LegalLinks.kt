package ru.online06.shop.ui.components

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import ru.online06.shop.AppConfig
import ru.online06.shop.R

/** Открывает юридическую страницу сайта в браузере (тексты живут на сайте, чтобы не расходиться с ним). */
private fun openLegal(context: android.content.Context, path: String) {
    val url = AppConfig.SHOP_SITE.trimEnd('/') + path
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        // Браузера нет — молча ничего не делаем.
    }
}

/** Три ссылки на документы: оферта, политика, согласие. */
@Composable
fun LegalLinks(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        listOf(
            R.string.legal_terms to "/terms",
            R.string.legal_privacy to "/privacy",
            R.string.legal_consent_doc to "/consent"
        ).forEach { (title, path) ->
            Text(
                text = stringResource(title),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 36.dp)
                    .clickable { openLegal(context, path) }
                    .padding(vertical = 8.dp)
            )
        }
    }
}

/** Галочка согласия на обработку данных со ссылками на документы. */
@Composable
fun ConsentCheckbox(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.Top) {
            Checkbox(checked = checked, onCheckedChange = onCheckedChange)
            Text(
                text = stringResource(R.string.legal_consent_prefix),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clickable { onCheckedChange(!checked) }
                    .padding(top = 12.dp)
            )
        }
        LegalLinks(modifier = Modifier.padding(start = 48.dp))
    }
}
