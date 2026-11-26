package ru.online06.shop.ui.contact

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.online06.shop.domain.model.Order
import ru.online06.shop.domain.model.PreferredMessenger
import ru.online06.shop.domain.model.Product
import ru.online06.shop.domain.repository.OrderRepository
import ru.online06.shop.domain.repository.ProductRepository
import ru.online06.shop.domain.repository.SettingsRepository
import ru.online06.shop.ui.navigation.Routes
import ru.online06.shop.util.UiState
import ru.online06.shop.util.toUserMessage
import javax.inject.Inject

/**
 * Что именно отправляем менеджеру.
 * Один экран обслуживает три случая: вопрос по товару, отправка заказа, общий вопрос.
 */
sealed interface ContactSubject {
    /** Вопрос по конкретному товару. */
    data class ProductQuestion(val product: Product) : ContactSubject

    /** Отправка оформленного заказа менеджеру. */
    data class OrderRequest(val order: Order) : ContactSubject

    /** Общий вопрос без товара и заказа. */
    data object General : ContactSubject
}

/** Данные экрана связи с менеджером. */
data class ContactUiState(
    val subject: ContactSubject,
    /** Мессенджер, который сейчас выбран (подставляется из настроек профиля). */
    val messenger: PreferredMessenger
)

/**
 * ViewModel экрана связи с менеджером.
 *
 * Маршрут contact?productId=&orderId= принимает оба аргумента,
 * поэтому один экран работает из карточки товара и из «Заказ оформлен».
 */
@HiltViewModel
class ContactViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    productRepository: ProductRepository,
    orderRepository: OrderRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    /** Товар, о котором пишет клиент (может отсутствовать). */
    private val productId: String? =
        savedStateHandle.get<String>(Routes.ARG_PRODUCT_ID)?.takeIf { it.isNotBlank() }

    /** Заказ, который клиент хочет отправить менеджеру (может отсутствовать). */
    private val orderId: Long = savedStateHandle.get<Long>(Routes.ARG_ORDER_ID) ?: 0L

    /** Содержимое сообщения — загружается один раз. */
    private val subject = flow<ContactSubject> {
        val resolved = when {
            orderId > 0L -> orderRepository.getById(orderId)
                ?.let { ContactSubject.OrderRequest(it) }
                ?: ContactSubject.General

            productId != null -> productRepository.getById(productId)
                ?.let { ContactSubject.ProductQuestion(it) }
                ?: ContactSubject.General

            else -> ContactSubject.General
        }
        emit(resolved)
    }

    val state: StateFlow<UiState<ContactUiState>> = combine(
        subject,
        settingsRepository.observePreferredMessenger()
    ) { content, messenger ->
        ContactUiState(subject = content, messenger = messenger)
    }
        // Тип указан явно, чтобы catch мог отдать UiState.Error.
        .map<ContactUiState, UiState<ContactUiState>> { value -> UiState.Success(value) }
        .catch { cause -> emit(UiState.Error(cause.toUserMessage())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    /**
     * Запоминает выбранный мессенджер: в следующий раз он подставится
     * и здесь, и в профиле.
     */
    fun selectMessenger(messenger: PreferredMessenger) {
        viewModelScope.launch { settingsRepository.setPreferredMessenger(messenger) }
    }
}