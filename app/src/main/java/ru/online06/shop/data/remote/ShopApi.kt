package ru.online06.shop.data.remote

import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

/*
 * ============================================================================
 *  ГОТОВЫЙ СЕРВЕРНЫЙ СЛОЙ (не активирован).
 *  Активация — 2 строки в di/DataModule.kt, описание: docs/BACKEND_MIGRATION.md
 * ============================================================================
 *
 * Здесь лежат DTO и Retrofit-интерфейс, повторяющие форму доменных моделей.
 * Когда появится российский REST-сервер, меняем биндинги в DataModule —
 * экраны, ViewModel и тема остаются без изменений.
 */

/** Ответ сервера на запрос каталога. */
@Serializable
data class CatalogResponseDto(
    /** Версия каталога — используется для кеша на телефоне. */
    val revision: Long = 0,
    val categories: List<CategoryDto> = emptyList(),
    val products: List<ProductDto> = emptyList()
)

/** Категория с сервера. */
@Serializable
data class CategoryDto(
    val slug: String,
    val title: String,
    val shortDescription: String = "",
    val sortOrder: Int = 0
)

/** Товар с сервера. Структура совпадает с assets/products.json —
 *  значит тот же файл можно отдать сервером без переделки. */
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

/** Запрос на создание заказа (POST /api/orders). */
@Serializable
data class CreateOrderRequestDto(
    val number: String,
    val customerName: String,
    val customerPhone: String,
    val customerAddress: String,
    val comment: String?,
    val deliveryType: String,
    val paymentType: String,
    val items: List<CreateOrderItemDto>
)

@Serializable
data class CreateOrderItemDto(
    val productId: String,
    val name: String,
    val price: Long,
    val quantity: Int
)

/** Ответ сервера на создание заказа: сервер присваивает свой номер. */
@Serializable
data class CreateOrderResponseDto(
    val orderId: Long,
    val number: String,
    val status: String = "NEW"
)

/**
 * Retrofit-интерфейс.
 * Базовый URL задаётся в di/RemoteModule.kt и хранится в AppConfig.
 */
interface ShopApi {

    /** Каталог целиком: категории и товары одним запросом. */
    @GET("api/catalog")
    suspend fun getCatalog(): CatalogResponseDto

    /** Каталог с ревизией: сервер отвечает 304, если на телефоне актуальная версия. */
    @GET("api/catalog")
    suspend fun getCatalog(@retrofit2.http.Header("X-Revision") revision: Long): CatalogResponseDto

    /** Отправляет заказ на сервер. */
    @POST("api/orders")
    suspend fun createOrder(@Body body: CreateOrderRequestDto): CreateOrderResponseDto

    /** Статус заказа по номеру (пригодится для обновления статусов в истории). */
    @GET("api/orders/{id}")
    suspend fun getOrder(@Path("id") orderId: Long): CreateOrderResponseDto
}
