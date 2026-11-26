package ru.online06.shop.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/*
 * Заказ и его позиции. Позиции связаны с заказом внешним ключом:
 * при удалении заказа удаляются и его строки (onDelete = CASCADE).
 */

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0,
    @ColumnInfo(name = "number") val number: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "customer_name") val customerName: String,
    @ColumnInfo(name = "customer_phone") val customerPhone: String,
    @ColumnInfo(name = "customer_address") val customerAddress: String,
    @ColumnInfo(name = "comment") val comment: String?,
    /** Строки: COURIER / PICKUP. */
    @ColumnInfo(name = "delivery_type") val deliveryType: String,
    /** Строки: CASH_ON_DELIVERY (пока единственный). */
    @ColumnInfo(name = "payment_type") val paymentType: String,
    @ColumnInfo(name = "items_total") val itemsTotal: Long,
    @ColumnInfo(name = "delivery_cost") val deliveryCost: Long,
    @ColumnInfo(name = "total") val total: Long,
    /** Строки: NEW / CONFIRMED / ASSEMBLING / READY / DELIVERED / CANCELLED. */
    @ColumnInfo(name = "status") val status: String
)

@Entity(
    tableName = "order_items",
    foreignKeys = [
        ForeignKey(
            entity = OrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["order_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("order_id")]
)
data class OrderItemEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id") val id: Long = 0,
    @ColumnInfo(name = "order_id") val orderId: Long,
    @ColumnInfo(name = "product_id") val productId: String,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "price") val price: Long,
    @ColumnInfo(name = "quantity") val quantity: Int
)

/**
 * Контейнер для Room: заказ + связанные позиции одной транзакцией.
 * Используется только внутри слоя data, наружу идёт доменный [ru.online06.shop.domain.model.Order].
 */
data class OrderWithItems(
    @Embedded val order: OrderEntity,
    @Relation(parentColumn = "id", entityColumn = "order_id")
    val items: List<OrderItemEntity>
)
