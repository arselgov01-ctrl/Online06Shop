package ru.online06.shop.data.assets

import ru.online06.shop.domain.model.Category

/**
 * Категории локальной реализации каталога.
 *
 * Почему в Kotlin, а не в products.json: категории — справочник из 6 записей,
 * их удобнее держать рядом с кодом и править одной строкой. Когда появится
 * сервер, они придут из GET /api/categories и этот файл можно будет удалить.
 *
 * slug совпадает с полем `category` товаров в products.json
 * и со значением categorySlug в AppConfig.BannerConfig.
 */
object LocalCategories {

    val all: List<Category> = listOf(
        Category(
            slug = "tools",
            title = "Строительный инструмент",
            shortDescription = "Шуруповёрты, перфораторы, наборы, уровни",
            sortOrder = 1
        ),
        Category(
            slug = "bikes",
            title = "Велосипеды",
            shortDescription = "Горные, городские, складные и детские",
            sortOrder = 2
        ),
        Category(
            slug = "pools",
            title = "Бассейны",
            shortDescription = "Каркасные и надувные, фильтры, тенты",
            sortOrder = 3
        ),
        Category(
            slug = "audio",
            title = "Наушники и электроника",
            shortDescription = "TWS, колонки, часы, зарядки",
            sortOrder = 4
        ),
        Category(
            slug = "home",
            title = "Товары для дома",
            shortDescription = "Техника, посуда, текстиль, климат",
            sortOrder = 5
        ),
        Category(
            slug = "other",
            title = "Прочее",
            shortDescription = "Дача, пикник, авто, подарки",
            sortOrder = 6
        )
    )

    /** Категория по slug или null, если такой нет. */
    fun bySlug(slug: String): Category? = all.firstOrNull { it.slug == slug }
}
