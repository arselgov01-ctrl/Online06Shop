package ru.online06.server

import kotlinx.html.*
import java.net.URLEncoder

/*
 * Страницы публичного сайта. Внешний вид повторяет приложение (цвета и формы — в site.css).
 * kotlinx.html сам экранирует весь текст, поэтому названия и описания из админки безопасны.
 */

private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

data class Viewer(val login: String, val isAdmin: Boolean)

internal fun HTML.siteLayout(
    pageTitle: String,
    description: String,
    active: String,
    query: String = "",
    viewer: Viewer? = null,
    content: FlowContent.() -> Unit
) {
    val fullTitle = if (pageTitle.isBlank()) "${Shop.NAME} — ${Shop.TAGLINE}" else "$pageTitle — ${Shop.NAME}"
    head {
        meta(charset = "utf-8")
        meta(name = "viewport", content = "width=device-width, initial-scale=1")
        title { +fullTitle }
        meta(name = "description", content = description)
        meta(name = "theme-color", content = "#0E8A3E")
        link(rel = "stylesheet", href = "/static/site.css")
    }
    body {
        div("header") {
            div("wrap header-in") {
                a(href = "/", classes = "logo") {
                    div("logo-mark") { +"06" }
                    div("logo-text") {
                        span("logo-name") { +Shop.NAME }
                        span("logo-tag") { +Shop.TAGLINE }
                    }
                }
                form(action = "/search", method = FormMethod.get, classes = "search") {
                    input(type = InputType.search, name = "q") {
                        placeholder = "Искать в ${Shop.NAME}"
                        value = query
                        attributes["aria-label"] = "Поиск по каталогу"
                    }
                    button(type = ButtonType.submit) { +"Найти" }
                }
                div("nav") {
                    a(href = "/", classes = if (active == "home") "active" else "") { +"Главная" }
                    a(href = "/catalog", classes = if (active == "catalog") "active" else "") { +"Каталог" }
                    a(href = "/contacts", classes = if (active == "contacts") "active" else "") { +"Контакты" }
                    if (viewer == null) {
                        a(href = "/login") { +"Войти" }
                    } else {
                        form(action = "/logout", method = FormMethod.post, classes = "navform") {
                            span("who") { +viewer.login }
                            button(type = ButtonType.submit) { +"Выйти" }
                        }
                    }
                }
            }
        }
        if (viewer != null && viewer.isAdmin) {
            div("adminbar") {
                div("wrap adminbar-in") {
                    span("adminbar-title") { +"Режим администратора" }
                    a(href = "/admin/products/new") { +"+ Добавить товар" }
                    a(href = "/admin/products") { +"Все товары" }
                    a(href = "/admin/categories") { +"Категории" }
                }
            }
        }
        div("wrap page") { content() }
        div("footer") {
            div("wrap footer-in") {
                div {
                    h3 { +Shop.NAME }
                    p { +Shop.TAGLINE }
                    p { +Shop.REGION }
                }
                div {
                    h3 { +"Контакты" }
                    p { a(href = Shop.PHONE_LINK) { +Shop.PHONE } }
                    p { a(href = "mailto:${Shop.EMAIL}") { +Shop.EMAIL } }
                    p { +Shop.ADDRESS }
                    p { +Shop.HOURS }
                }
                div {
                    h3 { +"Доставка" }
                    p { +"${Shop.DELIVERY_CITIES}: ${formatRubles(Shop.DELIVERY_PRICE)}, от ${formatRubles(Shop.FREE_DELIVERY_FROM)} бесплатно" }
                    p { +"Минимальный заказ ${formatRubles(Shop.MIN_ORDER)}" }
                    p { +"Самовывоз со склада в Магасе" }
                }
            }
            div("copy") { +"© ${Shop.NAME}, ${Shop.REGION}" }
        }
        script(src = "/static/site.js") { attributes["defer"] = "defer" }
    }
}

// ---------------------------------------------------------------- общие блоки

/** Картинка товара: цветная заглушка категории, поверх — фото, если оно загрузится. */
private fun FlowContent.productImage(product: ProductDto, extraClass: String = "") {
    div("ph ${placeholderClass(product.category)} $extraClass".trim()) {
        div("ph-icon") { +categoryIcon(product.category) }
        product.images.firstOrNull()?.let { src ->
            img(src = src, alt = product.name) {
                attributes["loading"] = "lazy"
                attributes["onerror"] = "this.remove()"
            }
        }
    }
}

private fun FlowContent.priceBlock(product: ProductDto, big: Boolean = false) {
    div(if (big) "p-price" else "price-row") {
        span("price") { +formatRubles(product.price) }
        if (product.oldPrice != null && product.oldPrice > product.price) {
            span("old") { +formatRubles(product.oldPrice) }
        }
        if (big) {
            discountPercent(product.price, product.oldPrice)?.let { span("badge big") { +"Скидка $it%" } }
        }
    }
}

private fun FlowContent.stockLabel(stock: Int, classes: String) {
    val cls = when (availability(stock)) {
        Availability.IN_STOCK -> "stock-in"
        Availability.LOW -> "stock-low"
        Availability.OUT -> "stock-out"
    }
    div("$classes $cls") { +availabilityText(stock) }
}

private fun FlowContent.productCard(product: ProductDto) {
    a(href = "/product/${enc(product.id)}", classes = "card") {
        div("card-img-wrap") {
            div("card-img ph ${placeholderClass(product.category)}") {
                discountPercent(product.price, product.oldPrice)?.let { div("badge") { +"Скидка $it%" } }
                div("ph-icon") { +categoryIcon(product.category) }
                product.images.firstOrNull()?.let { src ->
                    img(src = src, alt = product.name) {
                        attributes["loading"] = "lazy"
                        attributes["onerror"] = "this.remove()"
                    }
                }
            }
        }
        div("card-name") { +product.name }
        stockLabel(product.stock, "card-stock")
        priceBlock(product)
    }
}

private fun FlowContent.productGrid(products: List<ProductDto>) {
    div("grid") { products.forEach { productCard(it) } }
}

private fun FlowContent.sectionHead(title: String, linkText: String? = null, linkHref: String? = null) {
    div("sec-head") {
        h2 { +title }
        if (linkText != null && linkHref != null) a(href = linkHref, classes = "sec-all") { +linkText }
    }
}

private fun FlowContent.emptyState(title: String, text: String) {
    div("empty") {
        h2 { +title }
        p { +text }
        a(href = "/catalog", classes = "btn green") { +"Перейти в каталог" }
    }
}

private fun FlowContent.sortForm(action: String, sort: Sort, extra: Map<String, String> = emptyMap()) {
    form(action = action, method = FormMethod.get, classes = "filters") {
        extra.forEach { (k, v) -> hiddenInput(name = k) { value = v } }
        label { +"Сортировка " }
        select {
            name = "sort"
            Sort.entries.forEach { s ->
                option {
                    value = s.key
                    selected = s == sort
                    +s.title
                }
            }
        }
        button(type = ButtonType.submit, classes = "btn light") { +"Применить" }
    }
}

// ---------------------------------------------------------------- страницы

fun HTML.homePage(categories: List<CategoryDto>, products: List<ProductDto>, viewer: Viewer? = null) =
    siteLayout(
        pageTitle = "",
        description = "${Shop.NAME}: ${Shop.TAGLINE}. Инструмент, велосипеды, бассейны, электроника и товары для дома.",
        active = "home",
        viewer = viewer
    ) {
        div("banners") {
            BANNERS.forEach { b ->
                a(href = "/category/${b.categorySlug}", classes = "banner") {
                    style = "background:${b.color};color:#fff"
                    div("banner-title") { +b.title }
                    div("banner-sub") { +b.subtitle }
                }
            }
        }

        div("sec") {
            div("chips") {
                Shop.POPULAR_SEARCHES.forEach { q ->
                    a(href = "/search?q=${enc(q)}", classes = "chip") { +q }
                }
            }
        }

        val popular = products.filter { it.popular }.ifEmpty { products }.take(8)
        if (popular.isNotEmpty()) {
            div("sec") {
                sectionHead("Популярные товары")
                productGrid(sortProducts(popular, Sort.POPULAR))
            }
        }

        categories.sortedBy { it.sortOrder }.forEach { category ->
            val inCategory = sortProducts(products.filter { it.category == category.slug }, Sort.POPULAR)
            if (inCategory.isNotEmpty()) {
                div("sec") {
                    sectionHead(category.title, "Все (${inCategory.size})", "/category/${enc(category.slug)}")
                    div("hrow") { inCategory.take(10).forEach { productCard(it) } }
                }
            }
        }
    }

fun HTML.catalogPage(categories: List<CategoryDto>, products: List<ProductDto>, sort: Sort, viewer: Viewer? = null) =
    siteLayout(
        pageTitle = "Каталог",
        description = "Весь каталог ${Shop.NAME}: ${pluralProducts(products.size)} в ${categories.size} категориях.",
        active = "catalog",
        viewer = viewer
    ) {
        h1("page-title") { +"Каталог" }
        div("page-sub") { +pluralProducts(products.size) }
        div("sec") {
            div("cats") {
                categories.sortedBy { it.sortOrder }.forEach { c ->
                    val count = products.count { it.category == c.slug }
                    a(href = "/category/${enc(c.slug)}", classes = "cat") {
                        div("ph ${placeholderClass(c.slug)}") { div("ph-icon") { +categoryIcon(c.slug) } }
                        div("cat-body") {
                            div("cat-title") { +c.title }
                            if (c.shortDescription.isNotBlank()) div("cat-desc") { +c.shortDescription }
                            div("cat-count") { +pluralProducts(count) }
                        }
                    }
                }
            }
        }
        div("sec") {
            sectionHead("Все товары")
            sortForm("/catalog", sort)
            if (products.isEmpty()) emptyState("Каталог пока пуст", "Загляните позже.")
            else productGrid(sortProducts(products, sort))
        }
    }

fun HTML.categoryPage(category: CategoryDto, products: List<ProductDto>, sort: Sort, viewer: Viewer? = null) =
    siteLayout(
        pageTitle = category.title,
        description = category.shortDescription.ifBlank { "${category.title} в ${Shop.NAME}" },
        active = "catalog",
        viewer = viewer
    ) {
        div("crumbs") {
            a(href = "/") { +"Главная" }
            +" / "
            a(href = "/catalog") { +"Каталог" }
            +" / ${category.title}"
        }
        h1("page-title") { +category.title }
        div("page-sub") {
            if (category.shortDescription.isNotBlank()) +"${category.shortDescription} · "
            +pluralProducts(products.size)
        }
        if (viewer != null && viewer.isAdmin) {
            div("admin-actions") {
                a(href = "/admin/products/new", classes = "btn green") { +"+ Добавить товар" }
                a(href = "/admin/categories?edit=${enc(category.slug)}", classes = "btn light") { +"Изменить категорию" }
            }
        }
        sortForm("/category/${enc(category.slug)}", sort)
        if (products.isEmpty()) emptyState("В этой категории пока нет товаров", "Загляните в другие разделы каталога.")
        else productGrid(sortProducts(products, sort))
    }

fun HTML.searchPage(query: String, results: List<ProductDto>, viewer: Viewer? = null) =
    siteLayout(
        pageTitle = if (query.isBlank()) "Поиск" else "Поиск: $query",
        description = "Поиск по каталогу ${Shop.NAME}",
        active = "catalog",
        query = query,
        viewer = viewer
    ) {
        h1("page-title") { +"Поиск" }
        when {
            query.isBlank() -> {
                div("page-sub") { +"Введите, что ищете, или выберите частый запрос:" }
                div("sec") {
                    div("chips") {
                        Shop.POPULAR_SEARCHES.forEach { q -> a(href = "/search?q=${enc(q)}", classes = "chip") { +q } }
                    }
                }
            }
            results.isEmpty() -> emptyState("Ничего не найдено", "По запросу «$query» товаров нет. Попробуйте другое слово.")
            else -> {
                div("page-sub") { +"По запросу «$query»: ${pluralProducts(results.size)}" }
                div("sec") { productGrid(sortProducts(results, Sort.POPULAR)) }
            }
        }
    }

fun HTML.productPage(product: ProductDto, category: CategoryDto?, viewer: Viewer? = null) {
    val shortDescription = product.description.replace(Regex("\\s+"), " ").take(160)
    siteLayout(
        pageTitle = product.name,
        description = shortDescription.ifBlank { "${product.name} — ${formatRubles(product.price)}" },
        active = "catalog",
        viewer = viewer
    ) {
        div("crumbs") {
            a(href = "/") { +"Главная" }
            +" / "
            a(href = "/catalog") { +"Каталог" }
            if (category != null) {
                +" / "
                a(href = "/category/${enc(category.slug)}") { +category.title }
            }
        }
        div("product") {
            div("gallery") {
                val images = product.images.ifEmpty { listOf("") }
                images.forEach { src ->
                    div("g-item ph ${placeholderClass(product.category)}") {
                        div("ph-icon") { +categoryIcon(product.category) }
                        if (src.isNotBlank()) {
                            img(src = src, alt = product.name) { attributes["onerror"] = "this.remove()" }
                        }
                    }
                }
            }
            div {
                h1("p-title") { +product.name }
                stockLabel(product.stock, "p-stock")
                priceBlock(product, big = true)

                if (viewer != null && viewer.isAdmin) {
                    div("admin-actions") {
                        a(href = "/admin/products/${enc(product.id)}/edit", classes = "btn green") { +"Изменить" }
                        form(action = "/admin/products/${enc(product.id)}/delete", method = FormMethod.post) {
                            attributes["onsubmit"] = "return confirm('Удалить товар «' + this.dataset.name + '»?')"
                            attributes["data-name"] = product.name
                            button(type = ButtonType.submit, classes = "btn danger") { +"Удалить" }
                        }
                    }
                }

                if (product.description.isNotBlank()) {
                    div("p-block") {
                        h3 { +"Описание" }
                        div("p-desc") { +product.description }
                    }
                }
                if (product.specs.isNotEmpty()) {
                    div("p-block") {
                        h3 { +"Характеристики" }
                        div("specs") {
                            product.specs.forEach { (k, v) ->
                                div("spec") {
                                    span { +k }
                                    span { +v }
                                }
                            }
                        }
                    }
                }
                div("contact-box") {
                    p { +"Чтобы заказать или уточнить наличие, напишите менеджеру — ответим в рабочее время." }
                    val text = "Здравствуйте! Интересует товар: ${product.name} (${formatRubles(product.price)}). ${Shop.SITE}/product/${product.id}"
                    div("contact-btns") {
                        a(href = "https://wa.me/${Shop.WHATSAPP_NUMBER}?text=${enc(text)}", classes = "btn wa") { +"WhatsApp" }
                        a(href = "https://t.me/${Shop.TELEGRAM_USER}", classes = "btn tg") { +"Telegram" }
                        a(href = Shop.MAX_URL, classes = "btn max") { +"Max" }
                        a(href = Shop.PHONE_LINK, classes = "btn light") { +"Позвонить" }
                    }
                }
            }
        }
    }
}

fun HTML.contactsPage(viewer: Viewer? = null) =
    siteLayout(
        pageTitle = "Контакты и доставка",
        description = "Контакты, режим работы и условия доставки ${Shop.NAME}.",
        active = "contacts",
        viewer = viewer
    ) {
        h1("page-title") { +"Контакты и доставка" }
        div("sec") {
            div("specs") {
                listOf(
                    "Телефон" to Shop.PHONE,
                    "WhatsApp" to Shop.WHATSAPP_DISPLAY,
                    "Telegram" to "@${Shop.TELEGRAM_USER}",
                    "Почта" to Shop.EMAIL,
                    "Адрес" to Shop.ADDRESS,
                    "Режим работы" to Shop.HOURS,
                    "Доставка" to "${Shop.DELIVERY_CITIES}: ${formatRubles(Shop.DELIVERY_PRICE)}, от ${formatRubles(Shop.FREE_DELIVERY_FROM)} бесплатно",
                    "Минимальный заказ" to formatRubles(Shop.MIN_ORDER)
                ).forEach { (k, v) ->
                    div("spec") {
                        span { +k }
                        span { +v }
                    }
                }
            }
        }
        div("contact-box") {
            p { +"Напишите менеджеру — подскажем по наличию и оформим заказ." }
            div("contact-btns") {
                a(href = "https://wa.me/${Shop.WHATSAPP_NUMBER}", classes = "btn wa") { +"WhatsApp" }
                a(href = "https://t.me/${Shop.TELEGRAM_USER}", classes = "btn tg") { +"Telegram" }
                a(href = Shop.MAX_URL, classes = "btn max") { +"Max" }
                a(href = Shop.PHONE_LINK, classes = "btn light") { +"Позвонить" }
            }
        }
    }

fun HTML.notFoundPage(viewer: Viewer? = null) =
    siteLayout(pageTitle = "Страница не найдена", description = "Страница не найдена", active = "", viewer = viewer) {
        emptyState("Страница не найдена", "Возможно, товар удалён или ссылка набрана с ошибкой.")
    }

// ---------------------------------------------------------------- вход и регистрация

private fun FlowContent.errorList(errors: List<String>) {
    if (errors.isNotEmpty()) {
        div("err") { errors.forEach { div { +it } } }
    }
}

fun HTML.loginPage(viewer: Viewer?, login: String, next: String, errors: List<String>) =
    siteLayout(pageTitle = "Вход", description = "Вход в ${Shop.NAME}", active = "", viewer = viewer) {
        div("auth-card") {
            h1("page-title") { +"Вход" }
            errorList(errors)
            form(action = "/login", method = FormMethod.post) {
                hiddenInput(name = "next") { value = next }
                label("field") {
                    +"Логин"
                    input(type = InputType.text, name = "login") {
                        value = login
                        attributes["autocomplete"] = "username"
                        attributes["autocapitalize"] = "none"
                        required = true
                    }
                }
                label("field") {
                    +"Пароль"
                    input(type = InputType.password, name = "password") {
                        attributes["autocomplete"] = "current-password"
                        required = true
                    }
                }
                button(type = ButtonType.submit, classes = "btn green wide") { +"Войти" }
            }
            p("auth-alt") {
                +"Нет аккаунта? "
                a(href = "/register") { +"Зарегистрироваться" }
            }
        }
    }

fun HTML.registerPage(viewer: Viewer?, login: String, errors: List<String>) =
    siteLayout(pageTitle = "Регистрация", description = "Регистрация в ${Shop.NAME}", active = "", viewer = viewer) {
        div("auth-card") {
            h1("page-title") { +"Регистрация" }
            errorList(errors)
            form(action = "/register", method = FormMethod.post) {
                label("field") {
                    +"Логин (латиницей)"
                    input(type = InputType.text, name = "login") {
                        value = login
                        attributes["autocomplete"] = "username"
                        attributes["autocapitalize"] = "none"
                        required = true
                    }
                }
                label("field") {
                    +"Пароль (не короче ${Credentials.MIN_PASSWORD} символов)"
                    input(type = InputType.password, name = "password") {
                        attributes["autocomplete"] = "new-password"
                        required = true
                    }
                }
                label("field") {
                    +"Повторите пароль"
                    input(type = InputType.password, name = "password2") {
                        attributes["autocomplete"] = "new-password"
                        required = true
                    }
                }
                button(type = ButtonType.submit, classes = "btn green wide") { +"Создать аккаунт" }
            }
            p("auth-alt") {
                +"Уже есть аккаунт? "
                a(href = "/login") { +"Войти" }
            }
        }
    }
