package ru.online06.shop.ui.checkout

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import ru.online06.shop.domain.model.Order
import ru.online06.shop.domain.model.PreferredMessenger
import ru.online06.shop.domain.repository.OrderRepository
import ru.online06.shop.domain.repository.SettingsRepository
import ru.online06.shop.ui.navigation.Routes
import ru.online06.shop.util.UiState
import ru.online06.shop.util.toUserMessage
import javax.inject.Inject

/**
 * ViewModel экрана «Заказ оформлен».
 *
 * Читает только что созданный заказ из истории, чтобы показать его состав
 * и сумму. Заказ хранится локально, поэтому доступен и после перезапуска
 * приложения — клиент всегда сможет отправить его менеджеру ещё раз.
 */
@HiltViewModel
class OrderSuccessViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    orderRepository: OrderRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val orderId: Long = savedStateHandle.get<Long>(Routes.ARG_ORDER_ID) ?: 0L

    val state: StateFlow<UiState<Order>> = flow {
        emit(orderRepository.getById(orderId))
    }
        .map { order -> if (order == null) UiState.Empty else UiState.Success(order) }
        .catch { cause -> emit(UiState.Error(cause.toUserMessage())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    /** Мессенджер, выбранный клиентом в профиле (по умолчанию из настроек). */
    suspend fun currentMessenger(): PreferredMessenger =
        settingsRepository.observePreferredMessenger().first()
}
