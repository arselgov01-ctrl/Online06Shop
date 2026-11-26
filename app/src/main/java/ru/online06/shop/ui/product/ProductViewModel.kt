package ru.online06.shop.ui.product

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.online06.shop.R
import ru.online06.shop.domain.model.Product
import ru.online06.shop.domain.repository.CartRepository
import ru.online06.shop.domain.repository.FavoriteRepository
import ru.online06.shop.domain.repository.ProductRepository
import ru.online06.shop.ui.navigation.Routes
import ru.online06.shop.util.UiState
import ru.online06.shop.util.toUserMessage
import javax.inject.Inject

/** Данные карточки товара. */
data class ProductUiState(
    val product: Product,
    /** Выбранное количество (1 … остаток на складе). */
    val quantity: Int,
    val isFavorite: Boolean
) {
    /** Максимально допустимое количество = остаток на складе. */
    val maxQuantity: Int get() = product.stock.coerceAtLeast(1)

    /** Стоимость выбранного количества, ₽. */
    val quantityTotal: Long get() = product.price * quantity

    /** Можно ли увеличить количество. */
    val canIncrease: Boolean get() = quantity < maxQuantity
}

/**
 * ViewModel карточки товара.
 *
 * Id товара приходит из маршрута product/{productId} через SavedStateHandle,
 * поэтому поворот экрана и возврат из другого экрана не теряют выбранное
 * количество и состояние избранного.
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class ProductViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val productRepository: ProductRepository,
    private val cartRepository: CartRepository,
    private val favoriteRepository: FavoriteRepository
) : ViewModel() {

    private val productId: String = savedStateHandle.get<String>(Routes.ARG_PRODUCT_ID).orEmpty()

    private val refreshKey = MutableStateFlow(0)
    private val quantity = MutableStateFlow(1)

    /** Сообщения для snackbar (идентификаторы строк). */
    private val messagesFlow = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val messages: SharedFlow<Int> = messagesFlow

    /** Товар перечитывается при каждом изменении refreshKey (кнопка «Повторить»). */
    private val productFlow = refreshKey.flatMapLatest {
        flow { emit(productRepository.getById(productId)) }
    }

    val state: StateFlow<UiState<ProductUiState>> = combine(
        productFlow,
        favoriteRepository.observeFavoriteIds(),
        quantity
    ) { product, favoriteIds, selectedQuantity ->
        when {
            product == null -> UiState.Empty
            else -> UiState.Success(
                ProductUiState(
                    product = product,
                    quantity = selectedQuantity.coerceIn(1, product.stock.coerceAtLeast(1)),
                    isFavorite = product.id in favoriteIds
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

    /** Увеличивает количество, не выходя за остаток на складе. */
    fun increaseQuantity(current: Int, max: Int) {
        if (current < max) quantity.value = current + 1
    }

    /** Уменьшает количество (минимум 1). */
    fun decreaseQuantity(current: Int) {
        if (current > 1) quantity.value = current - 1
    }

    /** Добавляет выбранное количество в корзину. */
    fun addToCart(product: Product, selectedQuantity: Int) {
        if (!product.canBeOrdered) return
        viewModelScope.launch {
            cartRepository.add(productId = product.id, quantity = selectedQuantity)
            messagesFlow.tryEmit(R.string.added_to_cart)
            // После добавления возвращаем счётчик на 1 — так ведут себя маркетплейсы.
            quantity.value = 1
        }
    }

    /** Добавляет или убирает товар из избранного. */
    fun toggleFavorite(product: Product) {
        viewModelScope.launch { favoriteRepository.toggle(product) }
    }

    /** Повторная загрузка после ошибки. */
    fun retry() {
        viewModelScope.launch {
            productRepository.refresh()
            refreshKey.value += 1
        }
    }
}
