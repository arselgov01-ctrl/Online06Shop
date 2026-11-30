package ru.online06.shop.ui.checkout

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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.online06.shop.AppConfig
import ru.online06.shop.R
import ru.online06.shop.domain.model.CartItem
import ru.online06.shop.domain.model.Customer
import ru.online06.shop.domain.model.DeliveryType
import ru.online06.shop.domain.model.Order
import ru.online06.shop.domain.model.OrderDraft
import ru.online06.shop.domain.model.PaymentType
import ru.online06.shop.domain.model.deliveryCost
import ru.online06.shop.domain.repository.CartRepository
import ru.online06.shop.domain.repository.CustomerRepository
import ru.online06.shop.domain.repository.OrderRepository
import ru.online06.shop.util.PhoneMask
import ru.online06.shop.util.UiState
import ru.online06.shop.util.toUserMessage
import javax.inject.Inject

/**
 * Ошибки валидации.
 * Перечисление, а не строки: ViewModel не знает текстов,
 * экран сам подставляет подписи из strings.xml.
 */
enum class FieldError {
    NAME_TOO_SHORT,
    PHONE_INVALID,
    ADDRESS_TOO_SHORT,
    ORDER_TOO_SMALL
}

/** Данные экрана оформления заказа. */
data class CheckoutUiState(
    /** Сохранённые данные клиента — для подстановки в поля. */
    val savedCustomer: Customer = Customer(),
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val comment: String = "",
    val deliveryType: DeliveryType = DeliveryType.COURIER,
    val paymentType: PaymentType = PaymentType.CASH_ON_DELIVERY,
    val itemsTotal: Long = 0L,
    val deliveryCostValue: Long = 0L,
    val total: Long = 0L,
    val itemCount: Int = 0,
    val items: List<CartItem> = emptyList(),
    /** Активные ошибки полей. */
    val errors: Set<FieldError> = emptySet()
) {
    /** Телефон, показанный в поле с маской. */
    val maskedPhone: String get() = PhoneMask.format(phone)

    /** Телефон в виде цифр — передаётся в поле ввода. */
    val phoneDigits: String get() = PhoneMask.digits(phone)

    /** Минимальная сумма заказа. */
    val minOrderSum: Long get() = AppConfig.MIN_ORDER_SUM

    /** Заказ меньше минимального. */
    val belowMinimum: Boolean get() = AppConfig.MIN_ORDER_SUM > 0 && itemsTotal < AppConfig.MIN_ORDER_SUM

    /** Сколько не хватает до минимальной суммы. */
    val missingForMinimum: Long
        get() = if (belowMinimum) AppConfig.MIN_ORDER_SUM - itemsTotal else 0L

    /** Нужен ли адрес доставки (самовывоз использует адрес склада). */
    val needsAddress: Boolean get() = deliveryType == DeliveryType.COURIER

    /** Адрес самовывоза из конфигурации. */
    val pickupAddress: String get() = AppConfig.WAREHOUSE_ADDRESS

    /** Часы работы склада из конфигурации. */
    val pickupHours: String get() = AppConfig.WAREHOUSE_HOURS

    /** Подсказка при самовывозе из конфигурации. */
    val pickupHint: String get() = AppConfig.PICKUP_HINT

    /** Есть ли ошибки, блокирующие оформление. */
    val hasBlockingErrors: Boolean get() = errors.isNotEmpty()
}

/**
 * ViewModel оформления заказа.
 *
 * Валидация — чистая функция [validate], её можно проверить unit-тестами
 * без Android. Данные клиента после успешного заказа сохраняются на телефоне,
 * поэтому в следующий раз поля заполнятся автоматически.
 */
@HiltViewModel
class CheckoutViewModel @Inject constructor(
    private val cartRepository: CartRepository,
    private val customerRepository: CustomerRepository,
    private val orderRepository: OrderRepository
) : ViewModel() {

    /** Вводимые пользователем значения. */
    private val input = MutableStateFlow(InputState())

    /** true, пока заказ сохраняется — на это время кнопка блокируется. */
    private val submitting = MutableStateFlow(false)

    /** Сообщения для snackbar (идентификаторы строк). */
    private val messagesFlow = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val messages: SharedFlow<Int> = messagesFlow

    /** true — заказ в процессе сохранения. */
    val isSubmitting: StateFlow<Boolean> = submitting

    val state: StateFlow<UiState<CheckoutUiState>> = combine(
        cartRepository.observeCart(),
        customerRepository.observeCustomer(),
        input
    ) { items, savedCustomer, current ->
        if (items.isEmpty()) {
            UiState.Empty
        } else {
            val itemsTotal = items.sumOf { it.total }
            val delivery = deliveryCost(itemsTotal, current.deliveryType)

            val errors = validate(
                name = current.name,
                phone = current.phone,
                address = current.address,
                deliveryType = current.deliveryType,
                itemsTotal = itemsTotal
            )

            UiState.Success(
                CheckoutUiState(
                    savedCustomer = savedCustomer ?: Customer(),
                    name = current.name,
                    phone = current.phone,
                    address = current.address,
                    comment = current.comment,
                    deliveryType = current.deliveryType,
                    paymentType = current.paymentType,
                    itemsTotal = itemsTotal,
                    deliveryCostValue = delivery,
                    total = itemsTotal + delivery,
                    itemCount = items.sumOf { it.quantity },
                    items = items,
                    errors = errors
                )
            )
        }
    }
        .catch { cause -> emit(UiState.Error(cause.toUserMessage())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    /** Обновляет имя. */
    fun setName(value: String) {
        input.value = input.value.copy(name = value)
    }

    /**
     * Обновляет телефон. В состоянии хранится уже отформатированный текст «+7 (928) 930-06-06»:
     * «+» в начале однозначно показывает, что первая цифра — код страны (а не часть номера).
     */
    fun setPhone(value: String) {
        input.value = input.value.copy(phone = PhoneMask.format(value))
    }

    /** Обновляет адрес доставки. */
    fun setAddress(value: String) {
        input.value = input.value.copy(address = value)
    }

    /** Обновляет комментарий к заказу. */
    fun setComment(value: String) {
        input.value = input.value.copy(comment = value)
    }

    /** Переключает способ получения: курьер / самовывоз. */
    fun setDeliveryType(type: DeliveryType) {
        input.value = input.value.copy(deliveryType = type)
    }

    /** Выбирает способ оплаты. Сейчас доступен один, но список уже открыт для расширения. */
    fun setPaymentType(type: PaymentType) {
        input.value = input.value.copy(paymentType = type)
    }

    /**
     * Подставляет сохранённые данные клиента в пустые поля.
     * Экран вызывает это один раз при первом открытии.
     */
    fun applySavedCustomer(customer: Customer) {
        val current = input.value
        if (current.name.isBlank() && current.phone.isBlank() && customer.hasPhone) {
            input.value = current.copy(
                name = customer.name,
                phone = PhoneMask.format(customer.phone),
                address = customer.address
            )
        }
    }

    /**
     * Оформляет заказ.
     * Последовательность: валидация → сохранение данных клиента → запись заказа
     * (репозиторий сам очищает корзину) → переход на экран успеха.
     *
     * @param onDone вызывается с готовым заказом; экран перехода делает NavHost
     */
    fun placeOrder(onDone: (Order) -> Unit) {
        val current = input.value
        val errors = validate(
            name = current.name,
            phone = current.phone,
            address = current.address,
            deliveryType = current.deliveryType,
            itemsTotal = 0L
        )
        if (errors.isNotEmpty()) {
            messagesFlow.tryEmit(R.string.checkout_validation_failed)
            return
        }

        submitting.value = true
        viewModelScope.launch {
            runCatching {
                val items = cartRepository.observeCart().first()
                if (items.isEmpty()) error("Корзина пуста")

                val customer = Customer(
                    name = current.name.trim(),
                    phone = PhoneMask.normalize(current.phone),
                    address = current.address.trim()
                )

                // Данные клиента запоминаем только на телефоне.
                customerRepository.save(customer)

                orderRepository.place(
                    OrderDraft(
                        customer = customer,
                        deliveryType = current.deliveryType,
                        paymentType = current.paymentType,
                        comment = current.comment.trim().takeIf { it.isNotBlank() },
                        items = items
                    )
                )
            }.onSuccess { order ->
                submitting.value = false
                onDone(order)
            }.onFailure {
                submitting.value = false
                messagesFlow.tryEmit(R.string.checkout_error)
            }
        }
    }

    /**
     * Чистая функция валидации. Пустой набор — все поля корректны.
     *
     * @param itemsTotal передаётся 0, когда сумму проверять не нужно
     *                   (сумма проверяется отдельно по state.belowMinimum)
     */
    fun validate(
        name: String,
        phone: String,
        address: String,
        deliveryType: DeliveryType,
        itemsTotal: Long
    ): Set<FieldError> = buildSet {
        if (name.trim().length < 2) add(FieldError.NAME_TOO_SHORT)
        if (!PhoneMask.isValid(phone)) add(FieldError.PHONE_INVALID)
        if (deliveryType == DeliveryType.COURIER && address.trim().length < 5) {
            add(FieldError.ADDRESS_TOO_SHORT)
        }
        if (AppConfig.MIN_ORDER_SUM > 0 && itemsTotal in 1 until AppConfig.MIN_ORDER_SUM) {
            add(FieldError.ORDER_TOO_SMALL)
        }
    }

    /** Внутреннее состояние ввода. */
    private data class InputState(
        val name: String = "",
        val phone: String = "",
        val address: String = "",
        val comment: String = "",
        val deliveryType: DeliveryType = DeliveryType.COURIER,
        val paymentType: PaymentType = PaymentType.CASH_ON_DELIVERY
    )
}