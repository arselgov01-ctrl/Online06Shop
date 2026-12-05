package ru.online06.server

import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.html.respondHtml
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get

/** Публичный сайт: главная, каталог, категории, товар, поиск, контакты. Пароль не нужен. */
fun Route.siteRoutes(store: CatalogStore, users: UserStore) {

    get("/") {
        call.respondHtml(HttpStatusCode.OK) { homePage(store.listCategories(), store.listProducts(), call.viewer(users)) }
    }

    get("/catalog") {
        val sort = Sort.from(call.request.queryParameters["sort"])
        call.respondHtml(HttpStatusCode.OK) { catalogPage(store.listCategories(), store.listProducts(), sort, call.viewer(users)) }
    }

    get("/category/{slug}") {
        val slug = call.parameters["slug"].orEmpty()
        val category = store.category(slug)
        if (category == null) {
            call.respondHtml(HttpStatusCode.NotFound) { notFoundPage(call.viewer(users)) }
            return@get
        }
        val sort = Sort.from(call.request.queryParameters["sort"])
        val products = store.listProducts().filter { it.category == slug }
        call.respondHtml(HttpStatusCode.OK) { categoryPage(category, products, sort, call.viewer(users)) }
    }

    get("/product/{id}") {
        val product = store.product(call.parameters["id"].orEmpty())
        if (product == null) {
            call.respondHtml(HttpStatusCode.NotFound) { notFoundPage(call.viewer(users)) }
            return@get
        }
        val category = store.category(product.category)
        call.respondHtml(HttpStatusCode.OK) { productPage(product, category, call.viewer(users)) }
    }

    get("/search") {
        val query = call.request.queryParameters["q"].orEmpty().trim().take(100)
        val results = if (query.isBlank()) emptyList()
        else searchProducts(store.listProducts(), store.listCategories(), query)
        call.respondHtml(HttpStatusCode.OK) { searchPage(query, results, call.viewer(users)) }
    }

    get("/cart") {
        call.respondHtml(HttpStatusCode.OK) { cartPage(call.viewer(users)) }
    }

    get("/favorites") {
        call.respondHtml(HttpStatusCode.OK) { favoritesPage(call.viewer(users)) }
    }

    get("/profile") {
        call.respondHtml(HttpStatusCode.OK) { profilePage(call.viewer(users)) }
    }

    get("/settings") {
        call.respondHtml(HttpStatusCode.OK) { settingsPage(call.viewer(users)) }
    }

    get("/info") {
        call.respondHtml(HttpStatusCode.OK) { infoPage(call.viewer(users)) }
    }

    for (path in listOf("/privacy", "/consent", "/terms")) {
        get(path) {
            val doc = Legal.byPath(path)!!
            call.respondHtml(HttpStatusCode.OK) { legalPage(doc, call.viewer(users)) }
        }
    }

    get("/contacts") {
        call.respondHtml(HttpStatusCode.OK) { contactsPage(call.viewer(users)) }
    }

    get("/static/site.css") { call.respondResource("static/site.css", ContentType.Text.CSS) }
    get("/static/site.js") { call.respondResource("static/site.js", ContentType.Text.JavaScript) }

    get("/robots.txt") {
        call.respondText(
            "User-agent: *\nDisallow: /admin\nDisallow: /api/\nSitemap: ${Shop.SITE}/sitemap.xml\n",
            ContentType.Text.Plain
        )
    }
}

private suspend fun io.ktor.server.application.ApplicationCall.respondResource(path: String, type: ContentType) {
    val bytes = SiteResources.read(path)
    if (bytes == null) {
        respondText("Not found", status = HttpStatusCode.NotFound)
    } else {
        response.headers.append("Cache-Control", "public, max-age=300")
        respondText(bytes.toString(Charsets.UTF_8), type)
    }
}

private object SiteResources {
    fun read(path: String): ByteArray? =
        SiteResources::class.java.classLoader.getResourceAsStream(path)?.use { it.readBytes() }
}
