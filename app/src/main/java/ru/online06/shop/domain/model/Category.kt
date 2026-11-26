package ru.online06.shop.domain.model

/**
 * Категория каталога.
 *
 * slug — стабильный идентификатор: именно он лежит в поле `category` товара
 * и в AppConfig.BannerConfig.categorySlug. Никогда не меняйте slug без
 * изменения данных товаров.
 *
 * productCount — вычисляемое поле: сколько товаров категории есть в наличии.
 * Иконка подбирается в UI по slug (иконки — часть интерфейса, не данных).
 */
data class Category(
    val slug: String,
    val title: String,
    val shortDescription: String = "",
    val sortOrder: Int = 0,
    val productCount: Int = 0
)
