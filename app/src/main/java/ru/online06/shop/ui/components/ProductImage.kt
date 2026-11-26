package ru.online06.shop.ui.components

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import coil.compose.AsyncImage
import coil.request.ImageRequest
import ru.online06.shop.R
import ru.online06.shop.ui.theme.Online06Theme
import ru.online06.shop.util.ImagePlaceholder

/**
 * Карта локальных плейсхолдеров.
 * Компилятор проверяет, что ресурс существует: опечатка в имени = ошибка сборки,
 * а не молча пустая картинка на экране.
 */
private val LOCAL_DRAWABLES = mapOf(
    "img_tools" to R.drawable.img_tools,
    "img_bikes" to R.drawable.img_bikes,
    "img_pools" to R.drawable.img_pools,
    "img_audio" to R.drawable.img_audio,
    "img_home" to R.drawable.img_home,
    "img_other" to R.drawable.img_other,
    "img_placeholder_1" to R.drawable.img_placeholder_1,
    "img_placeholder_2" to R.drawable.img_placeholder_2
)

private val FALLBACK_DRAWABLE = R.drawable.img_placeholder_1

/**
 * Превращает значение поля `images` товара в модель для отрисовки:
 *  - «res:img_tools» → идентификатор локального drawable (работает без интернета);
 *  - «https://…»     → строка URL, которую загрузит Coil.
 *
 * Ничего не знает про домен — это чисто UI-функция.
 */
internal fun resolveImageModel(context: Context, raw: String?): Any {
    val value = raw?.trim().orEmpty()
    if (value.isEmpty()) return FALLBACK_DRAWABLE

    if (value.startsWith(ImagePlaceholder.RES_SCHEME)) {
        val name = value.removePrefix(ImagePlaceholder.RES_SCHEME)
        LOCAL_DRAWABLES[name]?.let { return it }
        // Неизвестное имя: пробуем найти ресурс по имени (пригодится для новых плейсхолдеров).
        val found = context.resources.getIdentifier(name, "drawable", context.packageName)
        return if (found != 0) found else FALLBACK_DRAWABLE
    }

    return value
}

/**
 * Картинка товара.
 *
 * Один композабл на все случаи: галерея, карточки в списках, корзина.
 * Пока включены плейсхолдеры — рисует локальный вектор, интернета не требует.
 *
 * @param image значение элемента списка Product.images (может быть null)
 */
@Composable
fun ProductImage(
    image: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    // remember — чтобы getIdentifier не вызывался на каждом кадре.
    val model = remember(image) { resolveImageModel(context, image) }

    when (model) {
        is Int -> Image(
            painter = painterResource(id = model),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )

        else -> AsyncImage(
            model = ImageRequest.Builder(context)
                .data(model)
                .crossfade(true)
                .build(),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
            // Пока картинка грузится или не смогла — показываем плейсхолдер.
            placeholder = painterResource(id = FALLBACK_DRAWABLE),
            error = painterResource(id = FALLBACK_DRAWABLE)
        )
    }
}

@Preview(showBackground = true, name = "Картинка товара (плейсхолдер)")
@Composable
private fun ProductImagePreview() {
    Online06Theme(darkTheme = false) {
        Box(modifier = Modifier.size(160.dp)) {
            ProductImage(
                image = ImagePlaceholder.RES_SCHEME + "img_tools",
                contentDescription = "Шуруповёрт",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }
    }
}
