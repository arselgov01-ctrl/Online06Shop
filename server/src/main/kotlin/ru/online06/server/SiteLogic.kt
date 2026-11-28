package ru.online06.server

/** Чистая логика сайта без Ktor и HTML — её легко проверять тестами. */

enum class Sort(val key: String, val title: String) {
    POPULAR("popular", "Популярные"),
    CHEAP("cheap", "Сначала дешёвые"),
    EXPENSIVE("expensive", "Сначала дорогие");

    companion object {
        fun from(key: String?): Sort = entries.firstOrNull { it.key == key } ?: POPULAR
    }
}

enum class Availability { IN_STOCK, LOW, OUT }

/** Как в приложении: 3 штуки и меньше — «осталось мало». */
fun availability(stock: Int): Availability = when {
    stock <= 0 -> Availability.OUT
    stock <= 3 -> Availability.LOW
    else -> Availability.IN_STOCK
}

fun availabilityText(stock: Int): String = when (availability(stock)) {
    Availability.OUT -> "Нет в наличии"
    Availability.LOW -> "Осталось мало: $stock шт."
    Availability.IN_STOCK -> "В наличии: $stock шт."
}

/** Процент скидки или null, если старой цены нет или она не выше текущей. */
fun discountPercent(price: Long, oldPrice: Long?): Int? {
    if (oldPrice == null || oldPrice <= price || oldPrice <= 0) return null
    val percent = ((oldPrice - price) * 100.0 / oldPrice).toInt()
    return if (percent >= 1) percent else null
}

fun sortProducts(products: List<ProductDto>, sort: Sort): List<ProductDto> = when (sort) {
    Sort.POPULAR -> products.sortedWith(compareByDescending<ProductDto> { it.popular }.thenBy { it.price })
    Sort.CHEAP -> products.sortedBy { it.price }
    Sort.EXPENSIVE -> products.sortedByDescending { it.price }
}

/** Поиск без учёта регистра: каждое слово запроса должно встретиться в названии, описании или категории. */
fun searchProducts(
    products: List<ProductDto>,
    categories: List<CategoryDto>,
    query: String
): List<ProductDto> {
    val words = query.lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
    if (words.isEmpty()) return emptyList()
    val titles = categories.associate { it.slug to it.title.lowercase() }
    return products.filter { p ->
        val haystack = (p.name + " " + p.description + " " + (titles[p.category] ?: "")).lowercase()
        words.all { it in haystack }
    }
}

/** «1 товар», «2 товара», «5 товаров». */
fun pluralProducts(n: Int): String {
    val mod100 = n % 100
    val mod10 = n % 10
    val word = when {
        mod100 in 11..14 -> "товаров"
        mod10 == 1 -> "товар"
        mod10 in 2..4 -> "товара"
        else -> "товаров"
    }
    return "$n $word"
}

/** Класс заглушки картинки по категории; неизвестные категории — серо-синий «other». */
fun placeholderClass(categorySlug: String): String =
    if (categorySlug in setOf("tools", "bikes", "pools", "audio", "home", "other")) "ph-$categorySlug" else "ph-other"

fun categoryIcon(categorySlug: String): String = when (categorySlug) {
    "tools" -> "🔧"
    "bikes" -> "🚲"
    "pools" -> "🏊"
    "audio" -> "🎧"
    "home" -> "🛋️"
    else -> "•••"
}
