package ru.online06.shop.ui.common

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import ru.online06.shop.R
import ru.online06.shop.domain.model.Product
import ru.online06.shop.domain.repository.CartRepository
import ru.online06.shop.domain.repository.FavoriteRepository

/**
 * Общая логика списков товаров: «добавить в корзину» и «переключить избранное».
 *
 * Используется ViewModel-ами главной, каталога, поиска и избранного,
 * поэтому поведение (подтверждение в snackbar, запрет добавления товара
 * без остатка) одинаково на всех экранах.
 *
 * Сообщения передаются идентификатором строки ресурса: экран сам переведёт его
 * в текст через getString — так ViewModel не зависит от Android-контекста.
 */
class ProductListActions(
    private val cartRepository: CartRepository,
    private val favoriteRepository: FavoriteRepository,
    private val scope: CoroutineScope
) {

    private val events = MutableSharedFlow<Int>(replay = 0, extraBufferCapacity = 4)

    /** Сообщения для snackbar: подписка экрана. */
    val messages: SharedFlow<Int> = events

    /** Добавляет одну штуку товара в корзину. Товар без остатка игнорируется. */
    fun addToCart(product: Product) {
        if (!product.canBeOrdered) return
        scope.launch {
            cartRepository.add(productId = product.id, quantity = 1)
            events.tryEmit(R.string.added_to_cart)
        }
    }

    /**
     * Добавляет или убирает товар из избранного.
     * При добавлении показываем подтверждение — пользователь видит,
     * что нажатие сработало.
     */
    fun toggleFavorite(product: Product) {
        scope.launch {
            val wasFavorite = favoriteRepository.isFavorite(product.id)
            favoriteRepository.toggle(product)
            if (!wasFavorite) events.tryEmit(R.string.favorites_added)
        }
    }
}
