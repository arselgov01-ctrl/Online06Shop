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
    pageClass: String = "",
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
        script {
            // Выбранная тема применяется до отрисовки, чтобы страница не мигала.
            unsafe { raw("try{var t=localStorage.getItem('o06.theme');if(t==='light'||t==='dark')document.documentElement.setAttribute('data-theme',t)}catch(e){}") }
        }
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
                span("region-badge") { +Shop.REGION_BADGE }
                // Поиск в шапке только на компьютере; на телефоне он стоит на страницах «Главная», «Каталог» и «Поиск», как в приложении.
                form(action = "/search", method = FormMethod.get, classes = "search header-search") {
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
        div(if (pageClass.isBlank()) "wrap page" else "wrap page $pageClass") { content() }
        div("footer") {
            div("wrap footer-in") {
                div {
                    h3 { +Shop.NAME }
                    p { +Shop.TAGLINE }
                    p { +Shop.REGION }
                }
                div {
                    h3 { +"Контакты" }
                    val c = Shop.contacts
                    if (c.phoneLink != null) p { a(href = c.phoneLink) { +(c.phoneDisplay ?: "") } }
                    if (c.email != null) p { a(href = "mailto:${c.email}") { +c.email } }
                    if (c.address != null) p { +c.address }
                    if (c.hours != null) p { +c.hours }
                    if (!c.hasAnyContact && c.address == null && c.hours == null && c.email == null) p { +"Контакты будут добавлены" }
                }
                div {
                    h3 { +"Доставка" }
                    p { +"${Shop.DELIVERY_CITIES}: ${formatRubles(Shop.DELIVERY_PRICE)}, от ${formatRubles(Shop.FREE_DELIVERY_FROM)} бесплатно" }
                    p { +"Минимальный заказ ${formatRubles(Shop.MIN_ORDER)}" }
                    p { +"Самовывоз со склада в Магасе" }
                }
            }
            div("legal-links wrap") {
                a(href = "/privacy") { +"Политика конфиденциальности" }
                a(href = "/consent") { +"Согласие на обработку данных" }
                a(href = "/terms") { +"Оферта и условия продажи" }
            }
            div("copy") { +"© ${Shop.NAME}, ${Shop.REGION}" }
        }
        bottomBar(active)
        script(src = "/static/site.js") { attributes["defer"] = "defer" }
    }
}

// Иконки вкладок (контурные; у активной вкладки закрашиваются части с классом f).
private const val ICON_HEART = """<svg viewBox="0 0 24 24"><path d="M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54L12 21.35z"/></svg>"""
private const val ICON_HOME = """<svg viewBox="0 0 24 24"><path class="f" d="M3 11.5 12 4l9 7.5V20a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z"/></svg>"""
private const val ICON_CATALOG = """<svg viewBox="0 0 24 24"><rect class="f" x="3" y="3" width="7" height="7" rx="1.5"/><rect class="f" x="14" y="3" width="7" height="7" rx="1.5"/><rect class="f" x="3" y="14" width="7" height="7" rx="1.5"/><rect class="f" x="14" y="14" width="7" height="7" rx="1.5"/></svg>"""
private const val ICON_CART = """<svg viewBox="0 0 24 24"><path class="f" d="M6.4 7H20l-2 8H7.4z"/><path d="M3 4h2.2l2.2 11h10.4l2-8H6.4"/><circle cx="9" cy="19.5" r="1.4"/><circle cx="17" cy="19.5" r="1.4"/></svg>"""
private const val ICON_PROFILE = """<svg viewBox="0 0 24 24"><circle class="f" cx="12" cy="8" r="4"/><path class="f" d="M4 21c0-4.4 3.6-7 8-7s8 2.6 8 7z"/></svg>"""

private data class Tab(val key: String, val href: String, val label: String, val icon: String)

/** Нижняя панель как в приложении: четыре вкладки, у «Корзины» бейдж с количеством. На телефоне видна, на компьютере скрыта. */
private fun FlowContent.bottomBar(active: String) {
    nav("bottombar") {
        listOf(
            Tab("home", "/", "Главная", ICON_HOME),
            Tab("catalog", "/catalog", "Каталог", ICON_CATALOG),
            Tab("cart", "/cart", "Корзина", ICON_CART),
            Tab("profile", "/profile", "Профиль", ICON_PROFILE)
        ).forEach { tab ->
            a(href = tab.href, classes = if (active == tab.key) "tab on" else "tab") {
                div("pill") { unsafe { raw(tab.icon) } }
                span { +tab.label }
                if (tab.key == "cart") span("cart-badge") { id = "cart-badge" }
            }
        }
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

private fun FlowContent.favButton(productId: String, big: Boolean = false) {
    button(type = ButtonType.button, classes = if (big) "fav big" else "fav") {
        attributes["data-fav"] = productId
        attributes["aria-label"] = "В избранное"
        unsafe { raw(ICON_HEART) }
    }
}

private fun FlowContent.addToCartButton(product: ProductDto, extraClasses: String = "", useQty: Boolean = false) {
    button(type = ButtonType.button, classes = "add-btn $extraClasses".trim()) {
        attributes["data-add"] = "1"
        attributes["data-id"] = product.id
        attributes["data-name"] = product.name
        attributes["data-price"] = product.price.toString()
        attributes["data-stock"] = product.stock.toString()
        attributes["data-cat"] = product.category
        if (useQty) attributes["data-useqty"] = "1"
        if (product.stock <= 0) {
            disabled = true
            +"Нет в наличии"
        } else {
            +"В корзину"
        }
    }
}

private fun FlowContent.productCard(product: ProductDto) {
    div("card") {
        a(href = "/product/${enc(product.id)}", classes = "card-link") {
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
            div("card-name") { +product.name }
            stockLabel(product.stock, "card-stock")
            priceBlock(product)
        }
        favButton(product.id)
        addToCartButton(product)
    }
}

private fun FlowContent.productGrid(products: List<ProductDto>) {
    div("grid") { products.forEach { productCard(it) } }
}

/** Поле поиска внутри страницы (только на телефоне), как на главной и в каталоге приложения. */
private fun FlowContent.pageSearch(query: String = "", autofocus: Boolean = false) {
    form(action = "/search", method = FormMethod.get, classes = "search page-search") {
        input(type = InputType.search, name = "q") {
            placeholder = "Искать в ${Shop.NAME}"
            value = query
            attributes["aria-label"] = "Поиск по каталогу"
            if (autofocus) attributes["autofocus"] = "autofocus"
        }
        button(type = ButtonType.submit) { +"Найти" }
    }
}

/** Кнопки связи с магазином: показываются только те, что заданы в настройках сервера. */
private fun FlowContent.contactButtons(whatsappText: String? = null) {
    val c = Shop.contacts
    div("contact-btns") {
        c.whatsappDigits?.let { n ->
            val href = if (whatsappText != null) "https://wa.me/$n?text=${enc(whatsappText)}" else "https://wa.me/$n"
            a(href = href, classes = "btn wa") { +"WhatsApp" }
        }
        // В Telegram и Max текст нельзя передать ссылкой: site.js копирует его в буфер при нажатии.
        c.telegramUser?.let {
            val href = if (whatsappText != null) "https://t.me/$it?text=${enc(whatsappText)}" else "https://t.me/$it"
            a(href = href, classes = "btn tg") {
                if (whatsappText != null) attributes["data-copy"] = whatsappText
                +"Telegram"
            }
        }
        c.maxUrl?.let {
            a(href = it, classes = "btn max") {
                if (whatsappText != null) attributes["data-copy"] = whatsappText
                +"Max"
            }
        }
        c.phoneLink?.let { a(href = it, classes = "btn light") { +"Позвонить" } }
    }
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
        pageSearch()
        div("banners") {
            BANNERS.forEach { b ->
                a(href = "/category/${b.categorySlug}", classes = "banner") {
                    style = "background:${b.color};color:#fff"
                    div("banner-title") { +b.title }
                    div("banner-sub") { +b.subtitle }
                    span("banner-arrow") { +"→" }
                }
            }
        }

        div("sec") {
            sectionHead("Популярные запросы")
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
        pageSearch()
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
        active = "",
        query = query,
        viewer = viewer
    ) {
        pageSearch(query, autofocus = query.isBlank())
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
        viewer = viewer,
        pageClass = if (product.stock > 0) "has-buybar" else ""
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
                div("p-head") {
                    h1("p-title") { +product.name }
                    favButton(product.id, big = true)
                }
                stockLabel(product.stock, "p-stock")
                priceBlock(product, big = true)

                if (product.stock > 0) {
                    div("buybar") {
                        attributes["data-price"] = product.price.toString()
                        attributes["data-stock"] = product.stock.toString()
                        div("stepper") {
                            button(type = ButtonType.button) {
                                attributes["data-step"] = "-1"
                                attributes["aria-label"] = "Меньше"
                                +"−"
                            }
                            span("qty") { id = "buy-qty"; +"1" }
                            button(type = ButtonType.button) {
                                attributes["data-step"] = "1"
                                attributes["aria-label"] = "Больше"
                                +"+"
                            }
                        }
                        div("buy-sum") {
                            small { +"Итого" }
                            b { id = "buy-total"; +formatRubles(product.price) }
                        }
                        addToCartButton(product, useQty = true)
                    }
                }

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
                                if (v.isBlank()) {
                                    div("spec solo") { span { +k.trim() } }
                                } else {
                                    div("spec") {
                                        span { +k.trim() }
                                        span { +v }
                                    }
                                }
                            }
                        }
                    }
                }
                if (Shop.contacts.hasAnyContact) {
                    div("contact-box") {
                        p { +"Чтобы заказать или уточнить наличие, напишите менеджеру — ответим в рабочее время." }
                        val text = "Здравствуйте! Интересует товар: ${product.name} (${formatRubles(product.price)}). ${Shop.SITE}/product/${product.id}"
                        contactButtons(text)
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
                val c = Shop.contacts
                listOfNotNull(
                    c.phoneDisplay?.let { "Телефон" to it },
                    c.whatsappDisplay?.let { "WhatsApp" to it },
                    c.telegramUser?.let { "Telegram" to "@$it" },
                    c.email?.let { "Почта" to it },
                    c.address?.let { "Адрес" to it },
                    c.hours?.let { "Режим работы" to it },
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
        if (Shop.contacts.hasAnyContact) {
            div("contact-box") {
                p { +"Напишите менеджеру — подскажем по наличию и оформим заказ." }
                contactButtons()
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
                label("check") {
                    input(type = InputType.checkBox, name = "consent") { value = "1"; required = true }
                    span {
                        +"Я даю "
                        a(href = "/consent", target = "_blank") { +"согласие на обработку персональных данных" }
                        +" и ознакомлен(а) с "
                        a(href = "/privacy", target = "_blank") { +"политикой конфиденциальности" }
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

// ---------------------------------------------------------------- корзина и профиль

/** Корзина целиком рисуется в браузере (site.js): товары лежат в localStorage, как в приложении они лежат на телефоне. */
fun HTML.cartPage(viewer: Viewer? = null) =
    siteLayout(pageTitle = "Корзина", description = "Корзина ${Shop.NAME}", active = "cart", viewer = viewer) {
        div {
            id = "cart-root"
            attributes["data-delivery"] = Shop.DELIVERY_PRICE.toString()
            attributes["data-free-from"] = Shop.FREE_DELIVERY_FROM.toString()
            attributes["data-min-order"] = Shop.MIN_ORDER.toString()
            val c = Shop.contacts
            attributes["data-wa"] = c.whatsappDigits ?: ""
            attributes["data-tg"] = c.telegramUser?.let { "https://t.me/$it" } ?: ""
            attributes["data-max"] = c.maxUrl ?: ""
            attributes["data-phone"] = c.phone ?: ""
            attributes["data-phone-display"] = c.phoneDisplay ?: ""
            attributes["data-warehouse"] = c.address ?: ""
            attributes["data-hours"] = c.hours ?: ""
            div("hint") { +"Загружаем корзину…" }
        }
    }

// Иконки меню профиля (контурные, цвет берут от текста).
private fun menuSvg(inner: String) =
    """<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">$inner</svg>"""

private val MI_GEAR = menuSvg("""<circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z"/>""")
private val MI_PENCIL = menuSvg("""<path d="M17 3a2.8 2.8 0 0 1 4 4L7.5 20.5 2 22l1.5-5.5z"/>""")
private val MI_HEART = menuSvg("""<path d="M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.7l-1-1.1a5.5 5.5 0 0 0-7.8 7.8l1 1.1L12 21.2l7.8-7.7 1-1.1a5.5 5.5 0 0 0 0-7.8z"/>""")
private val MI_PIN = menuSvg("""<path d="M21 10c0 7-9 13-9 13S3 17 3 10a9 9 0 0 1 18 0z"/><circle cx="12" cy="10" r="3"/>""")
private val MI_CARD = menuSvg("""<rect x="1.5" y="4.5" width="21" height="15" rx="2.5"/><path d="M1.5 10h21"/>""")
private val MI_SUPPORT = menuSvg("""<path d="M3 18v-6a9 9 0 0 1 18 0v6"/><path d="M21 19a2 2 0 0 1-2 2h-1a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2h3zM3 19a2 2 0 0 0 2 2h1a2 2 0 0 0 2-2v-3a2 2 0 0 0-2-2H3z"/>""")
private val MI_INFO = menuSvg("""<circle cx="12" cy="12" r="10"/><path d="M12 16v-4M12 8h.01"/>""")
private val MI_PACKAGE = menuSvg("""<path d="M16.5 9.4 7.5 4.2"/><path d="M21 16V8a2 2 0 0 0-1-1.7l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.7l7 4a2 2 0 0 0 2 0l7-4a2 2 0 0 0 1-1.7z"/><path d="m3.3 7 8.7 5 8.7-5M12 22V12"/>""")
private const val MI_PERSON = """<svg viewBox="0 0 24 24" fill="currentColor"><circle cx="12" cy="8" r="4.2"/><path d="M4 21c0-4.4 3.6-7 8-7s8 2.6 8 7z"/></svg>"""

private fun FlowContent.menuRow(href: String, icon: String, title: String, sub: String? = null) {
    a(href = href, classes = "menu-row") {
        span("mi") { unsafe { raw(icon) } }
        div("grow") {
            b { +title }
            if (sub != null) small { +sub }
        }
        span("chev") { +"›" }
    }
}

/**
 * Профиль как в приложении: шестерёнка настроек, аватар с именем и два блока строк меню.
 * Всё второстепенное (тема, мои данные, контакты, очистка) живёт на странице /settings.
 */
fun HTML.profilePage(viewer: Viewer?) =
    siteLayout(pageTitle = "Профиль", description = "Профиль ${Shop.NAME}", active = "profile", viewer = viewer, pageClass = "profile") {
        div("prof-top") {
            a(href = "/settings", classes = "prof-gear") {
                attributes["aria-label"] = "Настройки"
                unsafe { raw(MI_GEAR) }
            }
        }
        div("prof-head") {
            div("avatar") {
                unsafe { raw(MI_PERSON) }
                a(href = "/settings#data", classes = "avatar-edit") {
                    attributes["aria-label"] = "Изменить мои данные"
                    unsafe { raw(MI_PENCIL) }
                }
            }
            h1("prof-name") {
                id = "prof-name"
                attributes["data-fallback"] = viewer?.login ?: "Гость"
                +(viewer?.login ?: "Гость")
            }
            p("prof-sub") { +"Добро пожаловать в наш магазин!" }
        }

        div("menu") {
            menuRow("/favorites", MI_HEART, "Избранное", "Отмеченные сердечком")
            menuRow("/settings#data", MI_PIN, "Адреса доставки", "Имя, телефон и адрес для заказа")
            if (viewer != null && viewer.isAdmin) menuRow("/admin/products", MI_PACKAGE, "Управление товарами", "Режим администратора")
        }
        div("menu") {
            menuRow("/info#payment", MI_CARD, "Способы оплаты")
            menuRow("/contacts", MI_SUPPORT, "Поддержка")
            menuRow("/info", MI_INFO, "О магазине")
        }

        if (viewer == null) {
            div("contact-btns prof-auth") {
                a(href = "/login", classes = "btn green") { +"Войти" }
                a(href = "/register", classes = "btn light") { +"Регистрация" }
            }
        } else {
            form(action = "/logout", method = FormMethod.post, classes = "prof-logout") {
                button(type = ButtonType.submit, classes = "btn light wide") { +"Выйти из аккаунта" }
            }
        }
    }

/** Настройки (шестерёнка в профиле): аккаунт, мои данные, тема, данные браузера, контакты. */
fun HTML.settingsPage(viewer: Viewer?) =
    siteLayout(pageTitle = "Настройки", description = "Настройки ${Shop.NAME}", active = "profile", viewer = viewer) {
        div("page-head") {
            a(href = "/profile", classes = "back") { attributes["aria-label"] = "Назад"; +"‹" }
            h1("page-title") { +"Настройки" }
        }

        div("box") {
            h3 { +"Аккаунт" }
            if (viewer == null) {
                p("hint") { +"Войдите или зарегистрируйтесь, чтобы пользоваться сайтом под своим именем." }
                div("contact-btns") {
                    a(href = "/login", classes = "btn green") { +"Войти" }
                    a(href = "/register", classes = "btn light") { +"Регистрация" }
                }
            } else {
                div("row-link") {
                    b { +viewer.login }
                    span("role") { +(if (viewer.isAdmin) "Администратор" else "Покупатель") }
                }
                if (viewer.isAdmin) {
                    div("admin-actions") {
                        a(href = "/admin/products/new", classes = "btn green") { +"+ Добавить товар" }
                        a(href = "/admin/products", classes = "btn light") { +"Все товары" }
                        a(href = "/admin/categories", classes = "btn light") { +"Категории" }
                    }
                }
                form(action = "/logout", method = FormMethod.post) {
                    button(type = ButtonType.submit, classes = "btn light") { +"Выйти" }
                }
            }
        }

        div("box") {
            id = "data"
            h3 { +"Мои данные" }
            p("hint") { +"Имя, телефон и адрес хранятся только в этом браузере и подставляются при оформлении заказа." }
            form {
                id = "customer-form"
                label("fld") { +"Имя и фамилия"; input(type = InputType.text, name = "name") { attributes["autocomplete"] = "name" } }
                label("fld") { +"Телефон"; input(type = InputType.tel, name = "phone") { attributes["autocomplete"] = "tel" } }
                label("fld") { +"Адрес доставки"; input(type = InputType.text, name = "address") { attributes["autocomplete"] = "street-address" } }
                button(type = ButtonType.submit, classes = "btn green") { +"Сохранить" }
            }
        }

        div("box") {
            h3 { +"Тема" }
            div("chips themes") {
                id = "theme-chips"
                button(type = ButtonType.button, classes = "chip") { attributes["data-theme-set"] = "system"; +"Как в системе" }
                button(type = ButtonType.button, classes = "chip") { attributes["data-theme-set"] = "light"; +"Светлая" }
                button(type = ButtonType.button, classes = "chip") { attributes["data-theme-set"] = "dark"; +"Тёмная" }
            }
        }

        div("box") {
            h3 { +"Данные в этом браузере" }
            p("hint") { +"Корзина, избранное, имя, телефон и адрес хранятся только на этом устройстве. Их можно стереть." }
            button(type = ButtonType.button, classes = "btn light") {
                attributes["data-clear-all"] = "1"
                +"Очистить данные"
            }
        }

        div("box") {
            h3 { +"Контакты" }
            Shop.contacts.address?.let { p("hint") { +"Склад-магазин: $it" } }
            Shop.contacts.hours?.let { p("hint") { +"Часы работы: $it" } }
            if (Shop.contacts.hasAnyContact) contactButtons() else p("hint") { +"Контакты магазина будут добавлены." }
        }
    }

/** Оплата, доставка и сведения о магазине. */
fun HTML.infoPage(viewer: Viewer?) =
    siteLayout(pageTitle = "О магазине", description = "Оплата, доставка и сведения о ${Shop.NAME}", active = "profile", viewer = viewer) {
        div("page-head") {
            a(href = "/profile", classes = "back") { attributes["aria-label"] = "Назад"; +"‹" }
            h1("page-title") { +"О магазине" }
        }
        div("box") {
            h3 { +Shop.NAME }
            p("hint") { +Shop.TAGLINE }
            p("hint") { +Shop.REGION }
        }
        div("box") {
            id = "payment"
            h3 { +"Способы оплаты" }
            p("hint") { +"Наличными при получении заказа. Онлайн-оплату добавим позже." }
        }
        div("box") {
            h3 { +"Доставка" }
            p("hint") { +"${Shop.DELIVERY_CITIES}: ${formatRubles(Shop.DELIVERY_PRICE)}, при заказе от ${formatRubles(Shop.FREE_DELIVERY_FROM)} бесплатно." }
            p("hint") { +"Минимальная сумма заказа ${formatRubles(Shop.MIN_ORDER)}." }
            p("hint") { +"Самовывоз со склада в Магасе." }
            Shop.contacts.address?.let { p("hint") { +"Склад-магазин: $it" } }
            Shop.contacts.hours?.let { p("hint") { +"Часы работы: $it" } }
        }
        div("box legal-nav") {
            h3 { +"Документы" }
            a(href = "/terms") { +"Оферта и условия продажи" }
            a(href = "/privacy") { +"Политика конфиденциальности" }
            a(href = "/consent") { +"Согласие на обработку данных" }
        }
    }

/** Избранное хранится в браузере (localStorage); страница рисуется скриптом по данным /api/catalog. */
fun HTML.favoritesPage(viewer: Viewer? = null) =
    siteLayout(pageTitle = "Избранное", description = "Избранные товары ${Shop.NAME}", active = "profile", viewer = viewer) {
        h1("page-title") { +"Избранное" }
        div("sec") {
            div {
                id = "fav-root"
                div("hint") { +"Загружаем избранное…" }
            }
        }
    }


/** Страница юридического документа: политика, согласие, оферта. */
fun HTML.legalPage(doc: LegalDoc, viewer: Viewer?) =
    siteLayout(pageTitle = doc.title, description = doc.title + " — " + Shop.NAME, active = "profile", viewer = viewer) {
        div("page-head") {
            a(href = "/info", classes = "back") { attributes["aria-label"] = "Назад"; +"‹" }
            h1("page-title") { +doc.title }
        }
        if (!Legal.seller.isComplete) {
            div("warn") { +"Черновик: сведения о продавце появятся после регистрации ИП. Магазин работает в тестовом режиме." }
        }
        div("box legal") {
            p("hint") { +"Редакция от ${doc.updated}" }
            doc.sections.forEach { sec ->
                h3 { +sec.title }
                sec.paragraphs.forEach { p { +it } }
            }
        }
        div("box legal-nav") {
            a(href = "/privacy") { +"Политика конфиденциальности" }
            a(href = "/consent") { +"Согласие на обработку данных" }
            a(href = "/terms") { +"Оферта и условия продажи" }
        }
    }
