package ru.online06.server

/**
 * Данные магазина для сайта. Значения совпадают с app/.../AppConfig.kt — пока они дублируются;
 * позже вынесем в настройки, которые админ меняет на сайте.
 */
/**
 * Контакты магазина берутся из настроек сервера (переменные окружения SHOP_*), а не из кода и не из git:
 * репозиторий публичный, а на сайте не должно быть чужих или выдуманных номеров. Пока значение не задано,
 * соответствующая кнопка или строка на сайте скрыта.
 */
class Contacts(private val env: Map<String, String?>) {
    private fun get(key: String): String? = env[key]?.trim()?.takeIf { it.isNotEmpty() }

    /** Телефон в виде +7XXXXXXXXXX или null. */
    val phone: String? = get("SHOP_PHONE")?.let { normalizePhone(it) }
    val phoneDisplay: String? = phone?.let { formatPhone(it) }
    val phoneLink: String? = phone?.let { "tel:$it" }

    /** Номер WhatsApp только из цифр (для ссылки wa.me) или null. */
    val whatsappDigits: String? = get("SHOP_WHATSAPP")?.let { normalizePhone(it) }?.removePrefix("+")
    val whatsappDisplay: String? = get("SHOP_WHATSAPP")?.let { normalizePhone(it) }?.let { formatPhone(it) }

    val telegramUser: String? = get("SHOP_TELEGRAM")?.removePrefix("@")?.takeIf { Regex("^[A-Za-z0-9_]{4,32}$").matches(it) }
    val maxUrl: String? = get("SHOP_MAX")?.takeIf { it.startsWith("https://") && !it.contains(" ") }
    val email: String? = get("SHOP_EMAIL")?.takeIf { Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(it) }
    val address: String? = get("SHOP_ADDRESS")
    val hours: String? = get("SHOP_HOURS")

    val hasMessengers: Boolean get() = whatsappDigits != null || telegramUser != null || maxUrl != null
    val hasAnyContact: Boolean get() = hasMessengers || phone != null

    companion object {
        /** Российский номер из любого привычного написания → +7XXXXXXXXXX, иначе null. */
        fun normalizePhone(raw: String): String? {
            val digits = raw.filter { it.isDigit() }
            return when {
                digits.length == 11 && (digits.startsWith("7") || digits.startsWith("8")) -> "+7" + digits.drop(1)
                digits.length == 10 -> "+7$digits"
                else -> null
            }
        }

        /** +79626457474 → +7 (962) 645-74-74 */
        fun formatPhone(normalized: String): String {
            val d = normalized.removePrefix("+7")
            if (d.length != 10) return normalized
            return "+7 (${d.substring(0, 3)}) ${d.substring(3, 6)}-${d.substring(6, 8)}-${d.substring(8, 10)}"
        }
    }
}

object Shop {
    const val NAME = "Онлайн 06"
    const val TAGLINE = "Ходовые товары Ингушетии по честным ценам"
    const val REGION_BADGE = "Регион 06"
    const val REGION = "Республика Ингушетия (06)"
    const val SITE = "https://online06.ru"
    const val DELIVERY_CITIES = "Магас, Назрань, Карабулак"
    const val DELIVERY_PRICE = 199L
    const val FREE_DELIVERY_FROM = 5000L
    const val MIN_ORDER = 1000L

    val contacts = Contacts(System.getenv())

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
