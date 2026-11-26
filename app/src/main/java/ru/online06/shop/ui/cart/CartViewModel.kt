package ru.online06.shop.ui.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.online06.shop.AppConfig
import ru.online06.shop.domain.model.CartItem
import ru.online06.shop.domain.model.DeliveryType
import ru.online06.shop.domain.model.deliveryCost
import ru.online06.shop.domain.repository.CartRepository
import ru.online06.shop.util.UiState
import ru.online06.shop.util.toUserMessage
import javax.inject.Inject

/**
 * Разбивка суммы заказа. Считается в одном месте, чтобы корзина
 * и экран оформления всегда показывали одинаковые числа.
 */
data class CartSummary(
    /** Сумма только товаров, ₽. */
    val itemsTotal: Long,
    /** Стоимость доставки курьером (самовывоз = 0), ₽. */
    val deliveryCost: Long,
    /** Итог к оплате, ₽. */
    val total: Long,
    /** Сколько не хватает до бесплатной доставки (null — уже бесплатно). */
    val untilFreeDelivery: Long?
)

/** Данные экрана корзины. */
data class CartUiState(
    val items: List<CartItem>,
    val summary: CartSummary
) {
    /** Все ли позиции доступы в нужном количестве. */
    val allAvailable: Boolean get() = items.all { it.quantity <= it.product.stock }
}

/**
 * ViewModel корзины.
 *
 * Данные читаются из Room через CartRepository: любое изменение количества
 * сразу пересчитывает итоги, а бейдж на нижней панели обновляется сам.
 */
@HiltViewModel
class CartViewModel @Inject constructor(
    private val cartRepository: CartRepository
) : ViewModel() {

    val state: StateFlow<UiState<CartUiState>> = cartRepository.observeCart()
        .map<List<CartItem>, UiState<CartUiState>> { items ->
            if (items.isEmpty()) {
                UiState.Empty
            } else {
                val itemsTotal = items.sumOf { it.total }
                // В корзине показываем доставку курьером как предварительную:
                // точная сумма зависит от способа получения на шаге оформления.
                val delivery = deliveryCost(itemsTotal, DeliveryType.COURIER)

                UiState.Success(
                    CartUiState(
                        items = items,
                        summary = CartSummary(
                            itemsTotal = itemsTotal,
                            deliveryCost = delivery,
                            total = itemsTotal + delivery,
                            untilFreeDelivery = AppConfig.FREE_DELIVERY_FROM
                                .takeIf { it > itemsTotal }
                                ?.let { it - itemsTotal }
                        )
                    )
                )
            }
        }
        .catch { cause -> emit(UiState.Error(cause.toUserMessage())) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UiState.Loading
        )

    /** Прибавляет одну штуку. Ограничение по остатку проверяет репозиторий корзины. */
    fun increase(item: CartItem) {
        if (!item.canIncrease) return
        launchSetQuantity(cartRepository, item.product.id, item.quantity + 1)
    }

    /** Уменьшает количество; от 1 штуки — удаляет позицию. */
    fun decrease(item: CartItem) {
        launchSetQuantity(cartRepository, item.product.id, item.quantity - 1)
    }

    /** Задаёт точное количество (ввод с клавиатуры), 0 — удаляет. */
    fun setQuantity(item: CartItem, quantity: Int) {
        val bounded = quantity.coerceIn(0, item.product.stock)
        launchSetQuantity(cartRepository, item.product.id, bounded)
    }

    /** Удаляет позицию из корзины. */
    fun remove(item: CartItem) {
        launchRemove(cartRepository, item.product.id)
    }

    /** Очищает корзину целиком. */
    fun clear() {
        launchClear(cartRepository)
    }
}

/* ---------------------------------------------------------------------
 * Небольшие помощники запуска операций с корзиной.
 * Вынесены, чтобы не плодить одинаковые launch-блоки.
 * ------------------------------------------------------------------- */

private fun ViewModel.launchSetQuantity(repository: CartRepository, productId: String, quantity: Int) {
    viewModelScope.launch { repository.setQuantity(productId, quantity) }
}

private fun ViewModel.launchRemove(repository: CartRepository, productId: String) {
    viewModelScope.launch { repository.remove(productId) }
}

private fun ViewModel.launchClear(repository: CartRepository) {
    viewModelScope.launch { repository.clear() }
}