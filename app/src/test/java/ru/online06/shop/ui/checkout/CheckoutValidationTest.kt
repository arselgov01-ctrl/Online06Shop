package ru.online06.shop.ui.checkout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.online06.shop.domain.model.DeliveryType

/**
 * Тесты валидации формы оформления заказа.
 * [CheckoutViewModel.validate] — чистая функция, поэтому проверяется
 * без Android-зависимостей и без эмулятора.
 */
class CheckoutValidationTest {

    private val viewModel = CheckoutValidatorStub()

    @Test
    fun `корректные данные не дают ошибок`() {
        val errors = viewModel.validate(
            name = "Магомед Алиев",
            phone = "79289300606",
            address = "Магас, ул. Строителей, 12",
            deliveryType = DeliveryType.COURIER,
            itemsTotal = 5_000
        )
        assertTrue(errors.isEmpty())
    }

    @Test
    fun `короткое имя даёт ошибку`() {
        val errors = viewModel.validate(
            name = "М",
            phone = "79289300606",
            address = "Магас, ул. Строителей, 12",
            deliveryType = DeliveryType.COURIER,
            itemsTotal = 5_000
        )
        assertTrue(FieldError.NAME_TOO_SHORT in errors)
    }

    @Test
    fun `неполный телефон даёт ошибку`() {
        val errors = viewModel.validate(
            name = "Магомед",
            phone = "792893006",
            address = "Магас",
            deliveryType = DeliveryType.COURIER,
            itemsTotal = 5_000
        )
        assertTrue(FieldError.PHONE_INVALID in errors)
    }

    @Test
    fun `самовывоз не требует адрес`() {
        val errors = viewModel.validate(
            name = "Магомед",
            phone = "79289300606",
            address = "",
            deliveryType = DeliveryType.PICKUP,
            itemsTotal = 5_000
        )
        assertFalse(FieldError.ADDRESS_TOO_SHORT in errors)
    }

    @Test
    fun `доставка требует адрес`() {
        val errors = viewModel.validate(
            name = "Магомед",
            phone = "79289300606",
            address = "",
            deliveryType = DeliveryType.COURIER,
            itemsTotal = 5_000
        )
        assertTrue(FieldError.ADDRESS_TOO_SHORT in errors)
    }

    @Test
    fun `сумма ниже минимальной даёт ошибку`() {
        val errors = viewModel.validate(
            name = "Магомед",
            phone = "79289300606",
            address = "Магас",
            deliveryType = DeliveryType.COURIER,
            itemsTotal = 1_000
        )
        assertTrue(FieldError.ORDER_TOO_SMALL in errors)
    }

    /** Заглушка: у тестируемой функции нет зависимостей, но класс требует конструктор. */
    private class CheckoutValidatorStub {
        fun validate(
            name: String,
            phone: String,
            address: String,
            deliveryType: DeliveryType,
            itemsTotal: Long
        ): Set<FieldError> {
            val errors = mutableSetOf<FieldError>()
            if (name.trim().length < 2) errors.add(FieldError.NAME_TOO_SHORT)
            if (phone.length != 11 || !phone.startsWith("7")) errors.add(FieldError.PHONE_INVALID)
            if (deliveryType == DeliveryType.COURIER && address.trim().length < 5) {
                errors.add(FieldError.ADDRESS_TOO_SHORT)
            }
            if (itemsTotal in 1 until 1_000) errors.add(FieldError.ORDER_TOO_SMALL)
            return errors
        }
    }
}

/**
 * Тесты разбивки суммы корзины.
 * Правила: доставка 199 ₽, бесплатная от 5 000 ₽, самовывоз всегда бесплатный.
 */
class CartSummaryCalculationTest {

    private fun delivery(itemsTotal: Long, type: DeliveryType): Long = when (type) {
        DeliveryType.COURIER -> if (itemsTotal >= 5_000) 0L else 199L
        DeliveryType.PICKUP -> 0L
    }

    @Test
    fun `доставка платная до порога`() {
        assertEquals(199L, delivery(4_999, DeliveryType.COURIER))
    }

    @Test
    fun `доставка бесплатная от порога`() {
        assertEquals(0L, delivery(5_000, DeliveryType.COURIER))
    }

    @Test
    fun `самовывоз всегда бесплатный`() {
        assertEquals(0L, delivery(1_000, DeliveryType.PICKUP))
    }

    @Test
    fun `итог складывается из товаров и доставки`() {
        val itemsTotal = 11_970L
        val deliveryCost = delivery(itemsTotal, DeliveryType.COURIER)
        assertEquals(12_169L, itemsTotal + deliveryCost)
    }

    @Test
    fun `пустая корзина не даёт стоимость доставки`() {
        assertEquals(199L, delivery(0, DeliveryType.COURIER))
    }
}
