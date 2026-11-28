package ru.online06.server

import kotlinx.html.*

/*
 * HTML-страницы админки. Тексты экранируются библиотекой kotlinx.html автоматически,
 * поэтому введённое пользователем не может внедрить скрипт на страницу.
 */

private fun HTML.adminLayout(
    pageTitle: String,
    active: String,
    flash: String?,
    content: FlowContent.() -> Unit
) {
    head {
        meta(charset = "utf-8")
        meta(name = "viewport", content = "width=device-width, initial-scale=1")
        title { +"$pageTitle — Онлайн 06" }
        link(rel = "stylesheet", href = "/static/admin.css")
    }
    body {
        div("topbar") {
            span("brand") { +"Онлайн 06" }
            span("brand-sub") { +"админ-панель" }
            a(href = "/", classes = "nav") { +"← На сайт" }
            a(href = "/admin/products", classes = if (active == "products") "nav active" else "nav") { +"Товары" }
            a(href = "/admin/categories", classes = if (active == "categories") "nav active" else "nav") { +"Категории" }
        }
        div("container") {
            if (!flash.isNullOrBlank()) {
                div("flash") { +flash }
            }
            content()
        }
    }
}

private fun FlowContent.errorList(errors: List<String>) {
    if (errors.isNotEmpty()) {
        div("errors") {
            ul {
                for (error in errors) li { +error }
            }
        }
    }
}

private fun FlowContent.field(caption: String, hint: String? = null, control: FlowContent.() -> Unit) {
    div("field") {
        label { +caption }
        control()
        if (hint != null) div("hint") { +hint }
    }
}

// ---------------------------------------------------------------- товары

fun HTML.productsPage(products: List<ProductDto>, categories: List<CategoryDto>, flash: String?) =
    adminLayout("Товары", "products", flash) {
        val categoryTitles = categories.associate { it.slug to it.title }
        div("toolbar") {
            h1 { +"Товары (${products.size})" }
            a(href = "/admin/products/new", classes = "btn primary") { +"+ Добавить товар" }
        }
        table("grid") {
            thead {
                tr {
                    th { +"ID" }
                    th { +"Название" }
                    th { +"Категория" }
                    th { +"Цена" }
                    th { +"Остаток" }
                    th { +"Хит" }
                    th { +"" }
                }
            }
            tbody {
                for (p in products) {
                    tr {
                        td { code { +p.id } }
                        td { +p.name }
                        td { +(categoryTitles[p.category] ?: p.category) }
                        td { +formatRubles(p.price) }
                        td { +p.stock.toString() }
                        td { +(if (p.popular) "да" else "") }
                        td("actions") {
                            a(href = "/admin/products/${p.id}/edit", classes = "btn small") { +"Изменить" }
                            form(action = "/admin/products/${p.id}/delete", method = FormMethod.post, classes = "inline") {
                                attributes["onsubmit"] = "return confirm('Удалить этот товар?')"
                                button(type = ButtonType.submit, classes = "btn danger small") { +"Удалить" }
                            }
                        }
                    }
                }
            }
        }
    }

fun HTML.productFormPage(form: ProductForm, categories: List<CategoryDto>, errors: List<String>) =
    adminLayout(if (form.isNew) "Новый товар" else "Изменение товара", "products", null) {
        h1 { +(if (form.isNew) "Новый товар" else "Изменение товара") }
        errorList(errors)
        form(action = "/admin/products/save", method = FormMethod.post, classes = "card") {
            input(type = InputType.hidden, name = "isNew") { value = form.isNew.toString() }

            if (form.isNew) {
                field("ID товара", "Латиница, цифры, «-» и «_». Оставьте пустым — ID создастся автоматически.") {
                    input(type = InputType.text, name = "id") { value = form.id }
                }
            } else {
                field("ID товара") {
                    div("static") { code { +form.id } }
                    input(type = InputType.hidden, name = "id") { value = form.id }
                }
            }

            field("Название") {
                input(type = InputType.text, name = "name") { value = form.name }
            }
            field("Категория") {
                select {
                    name = "category"
                    for (c in categories) {
                        option {
                            value = c.slug
                            selected = c.slug == form.category
                            +c.title
                        }
                    }
                }
            }
            div("row") {
                field("Цена, ₽") {
                    input(type = InputType.number, name = "price") { value = form.price }
                }
                field("Старая цена, ₽", "Если указана — на витрине показывается скидка.") {
                    input(type = InputType.number, name = "oldPrice") { value = form.oldPrice }
                }
                field("Остаток, шт.") {
                    input(type = InputType.number, name = "stock") { value = form.stock }
                }
            }
            div("field check") {
                label {
                    input(type = InputType.checkBox, name = "popular") {
                        value = "1"
                        checked = form.popular
                    }
                    span { +" Популярный товар (показывать на главной)" }
                }
            }
            field("Описание") {
                textArea(rows = "6") {
                    name = "description"
                    +form.description
                }
            }
            field("Характеристики", "По одной в строке: «Название: значение». Например: Напряжение: 18 В") {
                textArea(rows = "6") {
                    name = "specs"
                    +form.specs
                }
            }
            field("Картинки", "Ссылки https://…, по одной в строке. Первая — главная.") {
                textArea(rows = "4") {
                    name = "images"
                    +form.images
                }
            }
            div("buttons") {
                button(type = ButtonType.submit, classes = "btn primary") { +"Сохранить" }
                a(href = "/admin/products", classes = "btn") { +"Отмена" }
            }
        }
    }

// ---------------------------------------------------------------- категории

fun HTML.categoriesPage(
    categories: List<CategoryDto>,
    productCounts: Map<String, Int>,
    form: CategoryForm,
    errors: List<String>,
    flash: String?
) = adminLayout("Категории", "categories", flash) {
    h1 { +"Категории (${categories.size})" }
    table("grid") {
        thead {
            tr {
                th { +"Код" }
                th { +"Название" }
                th { +"Порядок" }
                th { +"Товаров" }
                th { +"" }
            }
        }
        tbody {
            for (c in categories) {
                tr {
                    td { code { +c.slug } }
                    td { +c.title }
                    td { +c.sortOrder.toString() }
                    td { +(productCounts[c.slug] ?: 0).toString() }
                    td("actions") {
                        a(href = "/admin/categories?edit=${c.slug}", classes = "btn small") { +"Изменить" }
                        form(action = "/admin/categories/${c.slug}/delete", method = FormMethod.post, classes = "inline") {
                            attributes["onsubmit"] = "return confirm('Удалить категорию?')"
                            button(type = ButtonType.submit, classes = "btn danger small") { +"Удалить" }
                        }
                    }
                }
            }
        }
    }

    h2 { +(if (form.isNew) "Новая категория" else "Изменение категории") }
    errorList(errors)
    form(action = "/admin/categories/save", method = FormMethod.post, classes = "card") {
        input(type = InputType.hidden, name = "isNew") { value = form.isNew.toString() }
        if (form.isNew) {
            field("Код", "Строчная латиница, цифры, «-» и «_». Например: garden") {
                input(type = InputType.text, name = "slug") { value = form.slug }
            }
        } else {
            field("Код") {
                div("static") { code { +form.slug } }
                input(type = InputType.hidden, name = "slug") { value = form.slug }
            }
        }
        field("Название") {
            input(type = InputType.text, name = "title") { value = form.title }
        }
        field("Короткое описание") {
            input(type = InputType.text, name = "shortDescription") { value = form.shortDescription }
        }
        field("Порядок на экране", "Чем меньше число, тем выше категория.") {
            input(type = InputType.number, name = "sortOrder") { value = form.sortOrder }
        }
        div("buttons") {
            button(type = ButtonType.submit, classes = "btn primary") { +"Сохранить" }
            if (!form.isNew) a(href = "/admin/categories", classes = "btn") { +"Отмена" }
        }
    }
}
