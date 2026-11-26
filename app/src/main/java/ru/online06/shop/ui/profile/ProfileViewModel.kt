package ru.online06.shop.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.online06.shop.R
import ru.online06.shop.domain.model.Customer
import ru.online06.shop.domain.model.Order
import ru.online06.shop.domain.model.PreferredMessenger
import ru.online06.shop.domain.model.ThemeMode
import ru.online06.shop.domain.repository.CartRepository
import ru.online06.shop.domain.repository.CustomerRepository
import ru.online06.shop.domain.repository.FavoriteRepository
import ru.online06.shop.domain.repository.OrderRepository
import ru.online06.shop.domain.repository.ProductRepository
import ru.online06.shop.domain.repository.SettingsRepository
import ru.online06.shop.util.UiState
import ru.online06.shop.util.toUserMessage
import javax.inject.Inject

/** Данные экрана профиля. */
data class ProfileUiState(
    /** Данные клиента; null — клиент ещё ничего не заполнял. */
    val customer: Customer? = null,
    /** История заказов, новые сверху. */
    val orders: List<Order> = emptyList(),
    /** Мессенджер по умолчанию для отправки заказа. */
    val messenger: PreferredMessenger = PreferredMessenger.WHATSAPP,
    /** Выбранная тема оформления. */
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Количество товаров в избранном. */
    val favoritesCount: Int = 0
) {
    /** Есть ли оформленные заказы. */
    val hasOrders: Boolean get() = orders.isNotEmpty()
}

/**
 * ViewModel профиля: данные клиента, история заказов, настройки.
 *
 * Повтор заказа добавляет позиции обратно в корзину, ограничивая
 * количество текущим остатком на складе — то, что закончилось,
 * пропускается с сообщением клиенту.
 */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val customerRepository: CustomerRepository,
    private val orderRepository: OrderRepository,
    private val cartRepository: CartRepository,
    private val productRepository: ProductRepository,
    private val favoriteRepository: FavoriteRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    /** Сообщения для snackbar. */
    private val messagesFlow = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val messages: SharedFlow<Int> = messagesFlow

    val state: StateFlow<UiState<ProfileUiState>> = combine(
        customerRepository.observeCustomer(),
        orderRepository.observeAll(),
        favoriteRepository.observeFavoriteIds(),
        combine(
            settingsRepository.observePreferredMessenger(),
            settingsRepository.observeThemeMode()
        ) { messenger, theme -> messenger to theme }
    ) { customer, orders, favoriteIds, settings ->
        ProfileUiState(
            customer = customer,
            orders = orders,
            messenger = settings.first,
            themeMode = settings.second,
            favoritesCount = favoriteIds.size
        )
    }
        .map<ProfileUiState, UiState<ProfileUiState>> { value -> UiState.Success(value) }
        .catch { cause -> emit(UiState.Error(cause.toUserMessage())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    /** Сохраняет данные клиента (имя, телефон, адрес) на телефоне. */
    fun saveCustomer(customer: Customer) {
        viewModelScope.launch {
            customerRepository.save(customer)
            messagesFlow.tryEmit(R.string.profile_data_saved)
        }
    }

    /**
     * Повтор заказа: возвращает позиции в корзину.
     * Количество ограничивается текущим остатком; отсутствующие товары пропускаются.
     */
    fun repeatOrder(order: Order) {
        viewModelScope.launch {
            val products = productRepository.getByIds(order.items.map { it.productId })
                .associateBy { it.id }

            var addedAny = false
            var skipped = false

            order.items.forEach { item ->
                val product = products[item.productId]
                when {
                    product == null || product.stock <= 0 -> skipped = true
                    else -> {
                        // Не кладём в корзину больше, чем есть на складе сейчас.
                        cartRepository.add(item.productId, item.quantity.coerceAtMost(product.stock))
                        addedAny = true
                    }
                }
            }

            when {
                !addedAny -> messagesFlow.tryEmit(R.string.profile_repeat_unavailable)
                skipped -> messagesFlow.tryEmit(R.string.profile_repeat_partial)
                else -> messagesFlow.tryEmit(R.string.profile_repeat_added)
            }
        }
    }

    /** Запоминает мессенджер по умолчанию. */
    fun setMessenger(messenger: PreferredMessenger) {
        viewModelScope.launch { settingsRepository.setPreferredMessenger(messenger) }
    }

    /** Запоминает режим темы. */
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    /**
     * Стирает данные клиента с телефона.
     * Заказы и избранное остаются — они не содержат персональных данных.
     */
    fun clearPersonalData() {
        viewModelScope.launch {
            customerRepository.clear()
            messagesFlow.tryEmit(R.string.profile_data_cleared)
        }
    }
}
