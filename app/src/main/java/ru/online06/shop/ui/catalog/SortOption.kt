package ru.online06.shop.ui.catalog

import androidx.annotation.StringRes
import ru.online06.shop.R
import ru.online06.shop.domain.model.Product

/**
 * Варианты сортировки товаров в категории.
 * Подписи берутся из strings.xml, поэтому ViewModel не зависит от текстов.
 */
enum class SortOption(@StringRes val labelRes: Int) {
    /** Сначала популярные, внутри — по возрастанию цены. */
    POPULAR(R.string.sort_popular),

    /** Цена по возрастанию. */
    PRICE_ASC(R.string.sort_price_asc),

    /** Цена по убыванию. */
    PRICE_DESC(R.string.sort_price_desc);

    /** Возвращает отсортированный список. */
    fun apply(products: List<Product>): List<Product> = when (this) {
        POPULAR -> products.sortedWith(
            compareByDescending<Product> { it.isPopular }.thenBy { it.price }
        )
        PRICE_ASC -> products.sortedBy { it.price }
        PRICE_DESC -> products.sortedByDescending { it.price }
    }
}
