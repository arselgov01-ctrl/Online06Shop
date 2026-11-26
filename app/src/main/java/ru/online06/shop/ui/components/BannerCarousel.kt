package ru.online06.shop.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import ru.online06.shop.AppConfig
import ru.online06.shop.ui.theme.BannerShape
import ru.online06.shop.ui.theme.Online06Theme

/**
 * Карусель рекламных баннеров на главной.
 *
 * Поведение:
 *  - автоматически листается каждые AppConfig.BANNER_AUTO_SCROLL_MS миллисекунд;
 *  - во время свайпа автопрокрутка приостанавливается, чтобы не «вырывать» жест;
 *  - снизу точки-индикатор, активная точка шире и цветом бренда;
 *  - нажатие баннера открывает категорию или товар (маршрут решает экран «Главная»).
 *
 * @param banners список баннеров из AppConfig
 * @param onBannerClick колбэк с нажатым баннером
 */
@Composable
fun BannerCarousel(
    banners: List<AppConfig.BannerConfig>,
    onBannerClick: (AppConfig.BannerConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    if (banners.isEmpty()) return

    val pagerState = rememberPagerState(initialPage = 0) { banners.size }
    val isDragged by pagerState.interactionSource.collectIsDraggedAsState()

    // Автопрокрутка: перезапускается при изменении количества баннеров или жеста свайпа.
    LaunchedEffect(banners.size, isDragged) {
        if (banners.size < 2) return@LaunchedEffect

        while (true) {
            if (isDragged) {
                // Пользователь листает вручную — подождём.
                delay(400)
                continue
            }
            delay(AppConfig.BANNER_AUTO_SCROLL_MS)
            val nextPage = (pagerState.currentPage + 1) % banners.size
            runCatching { pagerState.animateScrollToPage(nextPage) }
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 12.dp
        ) { page ->
            val banner = banners[page]
            BannerItem(banner = banner, onClick = { onBannerClick(banner) })
        }

        // Точки-индикатор
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(banners.size) { index ->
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

/** Один баннер: цвет из конфига, заголовок, подзаголовок, стрелка «→». */
@Composable
private fun BannerItem(
    banner: AppConfig.BannerConfig,
    onClick: () -> Unit
) {
    val backgroundColor = Color(banner.backgroundColorHex or 0xFF000000)
    val contentColor = Color(banner.textColorHex or 0xFF000000)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
            .background(color = backgroundColor, shape = BannerShape)
            .clickable(onClick = onClick)
    ) {
        // Декоративный «луч» справа, чтобы баннер не был плоской заливкой.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(width = 90.dp, height = 90.dp)
                .background(
                    color = contentColor.copy(alpha = 0.12f),
                    shape = CircleShape
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = banner.title,
                style = MaterialTheme.typography.titleLarge,
                color = contentColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = banner.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = contentColor.copy(alpha = 0.85f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = "→",
            style = MaterialTheme.typography.headlineSmall,
            color = contentColor,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }
}

@Preview(showBackground = true, name = "Карусель баннеров")
@Composable
private fun BannerCarouselPreview() {
    Online06Theme(darkTheme = false) {
        BannerCarousel(
            banners = AppConfig.banners.take(3),
            onBannerClick = { }
        )
    }
}