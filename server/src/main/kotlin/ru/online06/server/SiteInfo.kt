package ru.online06.server

/**
 * Данные магазина для сайта. Значения совпадают с app/.../AppConfig.kt — пока они дублируются;
 * позже вынесем в настройки, которые админ меняет на сайте.
 */
object Shop {
    const val NAME = "Онлайн 06"
    const val TAGLINE = "Ходовые товары Ингушетии по честным ценам"
    const val REGION_BADGE = "Регион 06"
    const val REGION = "Республика Ингушетия (06)"
    const val SITE = "https://online06.ru"
    const val PHONE = "+7 (8734) 55-06-06"
    const val PHONE_LINK = "tel:+78734550606"
    const val EMAIL = "zakaz@online06.ru"
    const val WHATSAPP_NUMBER = "79289300606"
    const val WHATSAPP_DISPLAY = "+7 (928) 930-06-06"
    const val TELEGRAM_USER = "online06_manager"
    const val MAX_URL = "https://max.ru/online06_manager"
    const val ADDRESS = "г. Магас, ул. Строителей, 12 (склад-магазин)"
    const val HOURS = "Пн–Сб: 09:00–19:00, Вс: 10:00–16:00"
    const val DELIVERY_CITIES = "Магас, Назрань, Карабулак"
    const val DELIVERY_PRICE = 199L
    const val FREE_DELIVERY_FROM = 5000L
    const val MIN_ORDER = 1000L

    val POPULAR_SEARCHES = listOf(
        "шуруповёрт", "велосипед", "бассейн", "наушники",
        "робот-пылесос", "перфоратор", "термос", "умные часы"
    )
}

data class Banner(val title: String, val subtitle: String, val color: String, val categorySlug: String)

val BANNERS = listOf(
    Banner("Инструмент со склада в Магасе", "Шуруповёрты, перфораторы, наборы — заберите сегодня", "#0E8A3E", "tools"),
    Banner("Велосипеды к сезону", "Горные, городские и детские — от 8 990 ₽", "#2563EB", "bikes"),
    Banner("Бассейны и лето 06", "Каркасные бассейны с фильтром — доставка за 1 день", "#0891B2", "pools"),
    Banner("Наушники и электроника", "TWS, колонки, умные часы — гарантия 12 месяцев", "#7C3AED", "audio"),
    Banner("Товары для дома", "Робот-пылесосы, посуда, текстиль — со скидкой", "#E0119B", "home")
)
