package ru.online06.shop.util

import ru.online06.shop.AppConfig

/**
 * Картинки-заглушки на время разработки.
 *
 * Пока AppConfig.USE_NETWORK_IMAGES == false, репозиторий подменяет ссылки из
 * products.json на специальные маркеры вида «res:img_tools».
 * UI (ui/components/ProductImage.kt) превращает такой маркер в локальный
 * векторный drawable — приложение полностью работает без интернета.
 *
 * Доступные плейсхолдеры:
 *   img_tools, img_bikes, img_pools, img_audio, img_home, img_other,
 *   img_placeholder_1, img_placeholder_2
 *
 * Когда подключите свой CDN, поставьте USE_NETWORK_IMAGES = true —
 * код интерфейса менять не придётся.
 */
object ImagePlaceholder {

    /** Префикс маркера локальной картинки. */
    const val RES_SCHEME = "res:"

    /** Общие плейсхолдеры для «страниц» галереи. */
    private val GENERIC = listOf("img_placeholder_1", "img_placeholder_2")

    /** Максимальное количество страниц галереи у одного товара. */
    private const val MAX_PAGES = 3

    /**
     * Список маркеров картинок для галереи товара.
     * Первая страница — картинка категории, остальные — общие заглушки,
     * чтобы свайп галереи действительно что-то показывал.
     */
    fun markers(categorySlug: String, count: Int): List<String> {
        val pages = count.coerceIn(1, MAX_PAGES)
        val names = buildList {
            add(RES_SCHEME + categorySlug)
            var index = 0
            while (size < pages) {
                add(RES_SCHEME + GENERIC[index % GENERIC.size])
                index++
            }
        }
        return names
    }

    /** true — показывать локальные заглушки вместо сетевых ссылок. */
    val usePlaceholders: Boolean
        get() = !AppConfig.USE_NETWORK_IMAGES
}
