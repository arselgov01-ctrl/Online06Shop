package ru.online06.server

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCallPipeline
import io.ktor.server.application.call
import io.ktor.server.html.respondHtml
import io.ktor.http.ContentType
import io.ktor.server.request.contentLength
import io.ktor.server.request.receive
import io.ktor.server.request.receiveParameters
import io.ktor.server.request.uri
import io.ktor.server.response.respondRedirect
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.intercept
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import java.net.URLEncoder

/**
 * Админка: /admin/... Доступ только у вошедшего аккаунта с ролью администратора (вход на /login).
 * Вход безопасен только поверх HTTPS — на боевом сервере HTTPS обязателен (см. server/README.md).
 */
fun Route.adminRoutes(store: CatalogStore, users: UserStore, uploads: UploadStore) {
    route("/admin") {
        // Все страницы /admin доступны только вошедшему администратору (роль проверяется на сервере).
        intercept(ApplicationCallPipeline.Plugins) {
            val user = call.currentUser(users)
            when {
                user == null -> {
                    call.respondRedirect("/login?next=" + encode(call.request.uri))
                    finish()
                }
                !user.isAdmin -> {
                    call.respondText("Нет доступа: нужна роль администратора.", status = HttpStatusCode.Forbidden)
                    finish()
                }
            }
        }

        get { call.respondRedirect("/admin/products") }

        // ------------------------------------------------------------ картинки

        // Загрузка одной картинки: тело запроса — сами байты файла. Ответ: {"url":"/uploads/…"}.
        post("/upload") {
            if (!call.isSameOrigin()) {
                call.respondText("Запрос с чужого сайта отклонён.", status = HttpStatusCode.Forbidden)
                return@post
            }
            val declared = call.request.contentLength() ?: 0L
            if (declared > UploadStore.MAX_BYTES) {
                call.respondText("Файл слишком большой (не больше 15 МБ).", status = HttpStatusCode.PayloadTooLarge)
                return@post
            }
            val bytes = call.receive<ByteArray>()
            val url = uploads.save(bytes)
            if (url == null) {
                call.respondText(
                    "Это не картинка (нужны JPG, PNG, WebP или GIF, до 15 МБ).",
                    status = HttpStatusCode.BadRequest
                )
            } else {
                call.respondText("{\"url\":\"$url\"}", ContentType.Application.Json)
            }
        }

        // ------------------------------------------------------------ товары

        get("/products") {
            val products = store.listProducts().sortedBy { it.name.lowercase() }
            val categories = store.listCategories()
            val flash = call.request.queryParameters["msg"]
            call.respondHtml(HttpStatusCode.OK) { productsPage(products, categories, flash) }
        }

        get("/products/new") {
            val categories = store.listCategories()
            val form = ProductForm(isNew = true, category = categories.firstOrNull()?.slug ?: "")
            call.respondHtml(HttpStatusCode.OK) { productFormPage(form, categories, emptyList()) }
        }

        get("/products/{id}/edit") {
            val product = store.product(call.parameters["id"].orEmpty())
            if (product == null) {
                call.respondRedirect("/admin/products?msg=" + encode("Товар не найден"))
            } else {
                val categories = store.listCategories()
                call.respondHtml(HttpStatusCode.OK) {
                    productFormPage(ProductForm.from(product), categories, emptyList())
                }
            }
        }

        post("/products/save") {
            if (!call.isSameOrigin()) {
                call.respondText("Запрос с чужого сайта отклонён.", status = HttpStatusCode.Forbidden)
                return@post
            }
            val params = call.receiveParameters()
            val categories = store.listCategories()
            val form = ProductForm(
                isNew = params["isNew"] == "true",
                id = params["id"].orEmpty().trim(),
                name = params["name"].orEmpty(),
                category = params["category"].orEmpty(),
                price = params["price"].orEmpty(),
                oldPrice = params["oldPrice"].orEmpty(),
                stock = params["stock"].orEmpty(),
                popular = params["popular"] != null,
                description = params["description"].orEmpty(),
                specs = params["specs"].orEmpty(),
                images = params["images"].orEmpty()
            )

            val result = Validation.toDto(form, categories.map { it.slug }.toSet())
            val errors = result.errors.toMutableList()
            var dto = result.value

            if (dto != null) {
                if (form.isNew) {
                    val finalId = if (dto.id.isEmpty()) generateProductId(store) else dto.id
                    if (store.product(finalId) != null) {
                        errors.add("Товар с ID «$finalId» уже есть.")
                    } else {
                        dto = dto.copy(id = finalId)
                    }
                } else if (store.product(dto.id) == null) {
                    errors.add("Товар не найден — возможно, его уже удалили.")
                }
            }

            if (errors.isNotEmpty() || dto == null) {
                call.respondHtml(HttpStatusCode.BadRequest) { productFormPage(form, categories, errors) }
            } else {
                store.saveProduct(dto, form.isNew)
                call.respondRedirect("/admin/products?msg=" + encode("Сохранено: ${dto.name}"))
            }
        }

        post("/products/{id}/delete") {
            if (!call.isSameOrigin()) {
                call.respondText("Запрос с чужого сайта отклонён.", status = HttpStatusCode.Forbidden)
                return@post
            }
            val deleted = store.deleteProduct(call.parameters["id"].orEmpty())
            val message = if (deleted) "Товар удалён" else "Товар не найден"
            call.respondRedirect("/admin/products?msg=" + encode(message))
        }

        // ------------------------------------------------------------ категории

        get("/categories") {
            val categories = store.listCategories()
            val editSlug = call.request.queryParameters["edit"]
            val editing = editSlug?.let { slug -> categories.firstOrNull { it.slug == slug } }
            val form = if (editing != null) {
                CategoryForm.from(editing)
            } else {
                CategoryForm(isNew = true, sortOrder = ((categories.maxOfOrNull { it.sortOrder } ?: 0) + 1).toString())
            }
            val flash = call.request.queryParameters["msg"]
            call.respondHtml(HttpStatusCode.OK) {
                categoriesPage(categories, countProducts(store), form, emptyList(), flash)
            }
        }

        post("/categories/save") {
            if (!call.isSameOrigin()) {
                call.respondText("Запрос с чужого сайта отклонён.", status = HttpStatusCode.Forbidden)
                return@post
            }
            val params = call.receiveParameters()
            val form = CategoryForm(
                isNew = params["isNew"] == "true",
                slug = params["slug"].orEmpty().trim(),
                title = params["title"].orEmpty(),
                shortDescription = params["shortDescription"].orEmpty(),
                sortOrder = params["sortOrder"].orEmpty()
            )
            val result = Validation.toDto(form)
            val errors = result.errors.toMutableList()
            val dto = result.value

            if (dto != null) {
                val exists = store.category(dto.slug) != null
                if (form.isNew && exists) errors.add("Категория с кодом «${dto.slug}» уже есть.")
                if (!form.isNew && !exists) errors.add("Категория не найдена — возможно, её уже удалили.")
            }

            if (errors.isNotEmpty() || dto == null) {
                val categories = store.listCategories()
                call.respondHtml(HttpStatusCode.BadRequest) {
                    categoriesPage(categories, countProducts(store), form, errors, null)
                }
            } else {
                store.saveCategory(dto, form.isNew)
                call.respondRedirect("/admin/categories?msg=" + encode("Сохранено: ${dto.title}"))
            }
        }

        post("/categories/{slug}/delete") {
            if (!call.isSameOrigin()) {
                call.respondText("Запрос с чужого сайта отклонён.", status = HttpStatusCode.Forbidden)
                return@post
            }
            val message = when (store.deleteCategory(call.parameters["slug"].orEmpty())) {
                DeleteCategoryResult.DELETED -> "Категория удалена"
                DeleteCategoryResult.NOT_FOUND -> "Категория не найдена"
                DeleteCategoryResult.HAS_PRODUCTS -> "В категории есть товары. Сначала перенесите или удалите их."
            }
            call.respondRedirect("/admin/categories?msg=" + encode(message))
        }
    }
}

private fun encode(text: String): String = URLEncoder.encode(text, "UTF-8")

private fun countProducts(store: CatalogStore): Map<String, Int> =
    store.listProducts().groupingBy { it.category }.eachCount()

/** Автоматический ID нового товара, если администратор оставил поле пустым. */
private fun generateProductId(store: CatalogStore): String {
    var candidate: String
    do {
        candidate = "p" + System.currentTimeMillis().toString(36)
    } while (store.product(candidate) != null)
    return candidate
}
