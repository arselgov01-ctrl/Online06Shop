package ru.online06.shop.domain.model

/**
 * Товар — ДОМЕННАЯ модель.
 * Она не зависит от Room, JSON или сети: слои данных сами приводят свои
 * сущности к этой структуре. Замена локальных данных на REST API экраны не заметит.
 *
 * Цены хранятся в рублях целым числом (без копеек) — этого достаточно для
 * формата «12 990 ₽» и избавляет от ошибок округления double.
 */
data class Product(
    val id: String,
    val name: String,
    val categorySlug: String,
    val price: Long,
    val oldPrice: Long? = null,
    val description: String = "",
    val specs: List<Spec> = emptyList(),
    val images: List<String> = emptyList(),
    val stock: Int = 0,
    val isPopular: Boolean = false
) {
    /** Характеристика «ключ — значение» для карточки товара. */
    data class Spec(val key: String, val value: String)

    /** Есть ли действующая скидка. */
    val hasDiscount: Boolean
        get() = oldPrice != null && oldPrice > price

    /** Размер скидки в процентах (0, если скидки нет). */
    val discountPercent: Int
        get() {
            val old = oldPrice ?: return 0
            if (old <= price || price == 0L) return 0
            return (((old - price) * 100) / old).toInt()
        }

    /** Наличие в удобном виде для интерфейса. */
    val availability: Availability
        get() = when {
            stock <= 0 -> Availability.OUT_OF_STOCK
            stock <= 3 -> Availability.LOW
            else -> Availability.IN_STOCK
        }

    /** Можно ли положить в корзину хотя бы одну штуку. */
    val canBeOrdered: Boolean
        get() = stock > 0

    /** Первая картинка — используется в списках. */
    val previewImage: String?
        get() = images.firstOrNull()
}

enum class Availability {
    IN_STOCK,
    LOW,
    OUT_OF_STOCK
}
