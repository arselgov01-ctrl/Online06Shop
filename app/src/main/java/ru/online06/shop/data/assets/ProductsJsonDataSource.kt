package ru.online06.shop.data.assets

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import ru.online06.shop.di.IoDispatcher
import ru.online06.shop.domain.model.Product
import ru.online06.shop.util.ImagePlaceholder
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/*
 * Единственное место, которое знает про файл assets/products.json.
 * При переходе на сервер файл заменяется RemoteProductDataSource с Retrofit,
 * остальной код не меняется.
 */

/** Корневой объект файла products.json. */
@Serializable
internal data class ProductsFileDto(
    val products: List<ProductDto> = emptyList()
)

/** DTO товара — повторяет структуру JSON (kotlinx-serialization). */
@Serializable
internal data class ProductDto(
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

/**
 * Читает каталог из assets и превращает DTO в доменные модели.
 *
 * @throws IOException если файл отсутствует или повреждён — ошибку увидит
 *         экран через UiState.Error и покажет сообщение с кнопкой «Повторить».
 */
@Singleton
class ProductsJsonDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {

    /** Имя файла каталога внутри src/main/assets. */
    private val assetName = "products.json"

    suspend fun loadProducts(): List<Product> = withContext(ioDispatcher) {
        val raw = readAsset()
        val parsed = runCatching { json.decodeFromString<ProductsFileDto>(raw) }
            .getOrElse { cause ->
                throw IOException("Не удалось разобрать $assetName: ${cause.message}", cause)
            }
        parsed.products.map { it.toDomain() }
    }

    private fun readAsset(): String =
        context.assets.open(assetName).bufferedReader().use { reader -> reader.readText() }

    /** DTO → доменная модель (в том числе подмена картинок на плейсхолдеры). */
    private fun ProductDto.toDomain(): Product {
        val resolvedImages = when {
            ImagePlaceholder.usePlaceholders ->
                ImagePlaceholder.markers(category, this.images.size)
            else -> this.images
        }
        return Product(
            id = id,
            name = name,
            categorySlug = category,
            price = price,
            oldPrice = oldPrice?.takeIf { it > 0 },
            description = description,
            specs = specs.map { (key, value) -> Product.Spec(key, value) },
            images = resolvedImages,
            stock = stock,
            isPopular = popular
        )
    }

    /** JSON с настройками чтения: неизвестные поля игнорируем — файл переживёт обновление приложения. */
    companion object {
        val defaultJson: Json = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }
    }
}
