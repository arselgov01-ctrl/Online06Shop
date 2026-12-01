package ru.online06.shop.ui.navigation

import android.net.Uri

/**
 * ============================================================================
 *  Все маршруты приложения в одном месте.
 * ============================================================================
 *
 * Правила именования:
 *  - простые экраны: «home», «cart», «checkout»;
 *  - экраны с аргументом: «product/{productId}» — плейсхолдер в фигурных скобках;
 *  - для аргументов, которые приходят из ввода пользователя (поиск),
 *    используется Uri.encode — иначе слэш или «?» сломают маршрут.
 *
 * Новый экран добавляется так:
 *  1) константа маршрута здесь;
 *  2) builder-функция с аргументом, если он есть;
 *  3) composable(...) в Online06NavHost.
 */
object Routes {

    // --- Пять вкладок нижней панели ---------------------------------------
    const val HOME = "home"
    const val CATALOG = "catalog"
    const val SEARCH = "search?query={query}"
    const val CART = "cart"
    const val PROFILE = "profile"

    // --- Экраны внутри вкладок --------------------------------------------
    /** Товары одной категории. */
    const val CATEGORY = "category/{slug}"

    /** Карточка товара. */
    const val PRODUCT = "product/{productId}"

    /** Оформление заказа. */
    const val CHECKOUT = "checkout"

    /** Экран «Заказ оформлен» — нужен id заказа, чтобы показать состав. */
    const val ORDER_SUCCESS = "order_success/{orderId}"

    /** Избранное. */
    const val FAVORITES = "favorites"

    /**
     * Связь с менеджером. Оба аргумента необязательные:
     *  - productId — вопрос по товару из карточки;
     *  - orderId   — отправка оформленного заказа.
     * Если пусты — общий вопрос без деталей.
     */
    const val CONTACT = "contact?productId={productId}&orderId={orderId}"

    /** О приложении. */
    const val ABOUT = "about"

    /** Настройки (шестерёнка в профиле): тема, мессенджер, мои данные, контакты. */
    const val SETTINGS = "settings"

    /** История заказов клиента. */
    const val ORDERS = "orders"

    // --- Имена аргументов (используются в NavHost и SavedStateHandle) -----
    const val ARG_SLUG = "slug"
    const val ARG_PRODUCT_ID = "productId"
    const val ARG_ORDER_ID = "orderId"
    const val ARG_QUERY = "query"

    // --- Функции построения маршрутов -------------------------------------

    /** Вкладка «Поиск» с заранее подставленным запросом (чипсы, баннеры). */
    fun search(query: String = ""): String =
        if (query.isBlank()) {
            "search?query="
        } else {
            "search?query=" + Uri.encode(query.trim())
        }

    /** Товары выбранной категории. */
    fun category(slug: String): String = "category/" + Uri.encode(slug)

    /** Карточка товара. */
    fun product(productId: String): String = "product/" + Uri.encode(productId)

    /** Экран «Заказ оформлен». */
    fun orderSuccess(orderId: Long): String = "order_success/$orderId"

    /**
     * «Написать менеджеру».
     * @param productId вопрос по товару (null — не передавать)
     * @param orderId   отправка оформленного заказа (null — не передавать)
     */
    fun contact(productId: String? = null, orderId: Long? = null): String =
        "contact?productId=" +
            (productId?.takeIf { it.isNotBlank() }?.let { Uri.encode(it) } ?: "") +
            "&orderId=" +
            (orderId?.takeIf { it > 0L }?.toString() ?: "")
}
