package ru.online06.shop.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/*
 * Локальные сущности Room для корзины, избранного, данных клиента и поиска.
 * Это НЕ доменные модели: они описывают таблицы и сознательно живут в слое data.
 * Преобразование в доменные модели — в data/local/mapper/Mappers.kt.
 */

/** Таблица корзины. Хранится только id товара и количество. */
@Entity(tableName = "cart_items")
data class CartItemEntity(
    @PrimaryKey @ColumnInfo(name = "product_id") val productId: String,
    @ColumnInfo(name = "quantity") val quantity: Int,
    @ColumnInfo(name = "added_at") val addedAt: Long
)

/** Таблица избранного. */
@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey @ColumnInfo(name = "product_id") val productId: String,
    @ColumnInfo(name = "added_at") val addedAt: Long
)

/**
 * Данные клиента. В таблице всегда не более одной строки (id = 1).
 * Данные не покидают телефон: никакой синхронизации в приложении нет.
 */
@Entity(tableName = "customer")
data class CustomerEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: Int = CUSTOMER_ID,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "phone") val phone: String,
    @ColumnInfo(name = "address") val address: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
) {
    companion object {
        const val CUSTOMER_ID = 1
    }
}

/** История поисковых запросов — самое частое слово поднимается вверх. */
@Entity(tableName = "search_queries")
data class SearchQueryEntity(
    @PrimaryKey @ColumnInfo(name = "text") val text: String,
    @ColumnInfo(name = "used_at") val usedAt: Long
)
