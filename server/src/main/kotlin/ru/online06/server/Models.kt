package ru.online06.server

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Модели совпадают с DTO в Android-приложении (app/.../data/remote/ShopApi.kt)
 * и с форматом assets/products.json. Менять названия полей нельзя —
 * приложение разбирает ответ сервера по этим именам.
 */

@Serializable
data class CategoryDto(
    val slug: String,
    val title: String,
    val shortDescription: String = "",
    val sortOrder: Int = 0
)

@Serializable
data class ProductDto(
    val id: String,
    val name: String,
    val category: String,
    val price: Long,
    val oldPrice: Long? = null,
    val description: String = "",
    val specs: Map<String, String> = emptyMap(),
    val images: List<String> = emptyList(),
    val stock: Int = 0,
    val popular: Boolean = false
)

@Serializable
data class CatalogResponse(
    val revision: Long = 0,
    val categories: List<CategoryDto> = emptyList(),
    val products: List<ProductDto> = emptyList()
)

/** Единый JSON-парсер сервера. */
val AppJson: Json = Json {
    ignoreUnknownKeys = true
    // Отдаём все поля, даже со значениями по умолчанию, — приложению так проще.
    encodeDefaults = true
}
