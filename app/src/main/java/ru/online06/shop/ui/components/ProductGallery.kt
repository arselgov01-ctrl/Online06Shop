package ru.online06.shop.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.online06.shop.ui.theme.Online06Theme
import ru.online06.shop.ui.theme.ProductCardShape
import ru.online06.shop.util.ImagePlaceholder

/**
 * Галерея фото товара.
 *
 * Свайп между страницами HorizontalPager, под ним точки-индикатор
 * (видны, только если страниц больше одной).
 *
 * Пока включены плейсхолдеры, страницы — векторные картинки: свайп
 * работает без интернета.
 */
@Composable
fun ProductGallery(
    images: List<String>,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val pages = if (images.isEmpty()) listOf(ImagePlaceholder.RES_SCHEME + "img_placeholder_1") else images
    val pagerState = rememberPagerState(initialPage = 0) { pages.size }

    androidx.compose.foundation.layout.Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(ProductCardShape)
                    .background(color = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                ProductImage(
                    image = pages[page],
                    contentDescription = contentDescription,
                    modifier = Modifier.fillMaxSize()
                )

                if (pages.size > 1) {
                    androidx.compose.material3.Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    ) {
                        androidx.compose.material3.Text(
                            text = "${page + 1} / ${pages.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        if (pages.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(pages.size) { index ->
                    val isActive = index == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(width = if (isActive) 18.dp else 6.dp, height = 6.dp)
                            .background(
                                color = if (isActive) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outline
                                },
                                shape = CircleShape
                            )
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Галерея товара")
@Composable
private fun ProductGalleryPreview() {
    Online06Theme(darkTheme = false) {
        ProductGallery(
            images = listOf(
                ImagePlaceholder.RES_SCHEME + "img_tools",
                ImagePlaceholder.RES_SCHEME + "img_placeholder_1",
                ImagePlaceholder.RES_SCHEME + "img_placeholder_2"
            ),
            contentDescription = "Шуруповёрт"
        )
    }
}
