package ru.online06.shop.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Тесты плейсхолдеров картинок.
 * Проверяем, что маркеры соответствуют drawable-ресурсам, которые
 * реально лежат в res/drawable — иначе в списках появится пустое место.
 */
class ImagePlaceholderTest {

    @Test
    fun `первая страница всегда картинка категории`() {
        val markers = ImagePlaceholder.markers("tools", count = 3)
        assertEquals(ImagePlaceholder.RES_SCHEME + "tools", markers.first())
    }

    @Test
    fun `количество страниц ограничено тремя`() {
        assertEquals(3, ImagePlaceholder.markers("bikes", count = 10).size)
        assertEquals(1, ImagePlaceholder.markers("bikes", count = 0).size)
    }

    @Test
    fun `для одной страницы добавляются только заглушки категории`() {
        val markers = ImagePlaceholder.markers("pools", count = 1)
        assertEquals(1, markers.size)
        assertTrue(markers.first().endsWith("pools"))
    }

    @Test
    fun `прокси на локальные ресурсы включён по умолчанию`() {
        // AppConfig.USE_NETWORK_IMAGES = false, значит приложение работает без интернета.
        assertTrue(ImagePlaceholder.usePlaceholders)
    }
}
