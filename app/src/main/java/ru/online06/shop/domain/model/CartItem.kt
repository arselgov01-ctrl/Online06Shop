package ru.online06.shop.domain.model

/**
 * Позиция корзины: товар + количество.
 * Умножение цены делается здесь, чтобы экраны и ViewModel не считали сами.
 */
data class CartItem(
    val product: Product,
    val quantity: Int
) {
    /** Сумма позиции, ₽. */
    val total: Long
        get() = product.price * quantity

    /** Можно ли ещё увеличить количество (не превышая остаток на складе). */
    val canIncrease: Boolean
        get() = quantity < product.stock

    /** Можно ли уменьшить количество. */
    val canDecrease: Boolean
        get() = quantity > 1
}
