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
            field("Характеристики", "Пишите как удобно, по одной в строке. «Название: значение» покажется двумя столбцами, любая другая строка — одной.") {
                textArea(rows = "8") {
                    name = "specs"
                    +form.specs
                }
            }
            field("Картинки", "Первая — главная. Можно загрузить сразу несколько фото; «★» делает фото главным.") {
                div("uploader") {
                    id = "uploader"
                    div("thumbs") { id = "thumbs" }
                    label("btn") {
                        attributes["for"] = "pick"
                        +"+ Добавить фото"
                    }
                    input(type = InputType.file) {
                        id = "pick"
                        attributes["accept"] = "image/*"
                        attributes["multiple"] = "multiple"
                        attributes["hidden"] = "hidden"
                    }
                    div("hint") { id = "upmsg" }
                    a(href = "#", classes = "hint") {
                        attributes["onclick"] = "var t=document.getElementById('images');t.style.display=t.style.display==='none'?'':'none';return false;"
                        +"Вставить ссылку на картинку вручную"
                    }
                    textArea(rows = "4") {
                        id = "images"
                        name = "images"
                        attributes["style"] = "display:none"
                        +form.images
                    }
                }
            }
            div("buttons") {
                button(type = ButtonType.submit, classes = "btn primary") { +"Сохранить" }
                a(href = "/admin/products", classes = "btn") { +"Отмена" }
            }
        }
        script { unsafe { raw(UPLOADER_JS) } }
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


/** Загрузка фото в форме товара: уменьшает снимок в браузере, отправляет на сервер, показывает превью. */
private val UPLOADER_JS = """
(function () {
  var area = document.getElementById('images');
  var thumbs = document.getElementById('thumbs');
  var pick = document.getElementById('pick');
  var msg = document.getElementById('upmsg');
  if (!area || !thumbs || !pick) return;
  function list() { return area.value.split('\n').map(function (x) { return x.trim(); }).filter(Boolean); }
  function save(a) { area.value = a.join('\n'); draw(); }
  function draw() {
    var a = list();
    thumbs.innerHTML = '';
    a.forEach(function (url, i) {
      var box = document.createElement('div'); box.className = 'thumb';
      var img = document.createElement('img'); img.src = url; img.alt = '';
      var bar = document.createElement('div'); bar.className = 'thumb-bar';
      if (i > 0) {
        var star = document.createElement('button'); star.type = 'button'; star.textContent = '★'; star.title = 'Сделать главной';
        star.onclick = function () { var b = list(); var x = b.splice(i, 1)[0]; b.unshift(x); save(b); };
        bar.appendChild(star);
      } else {
        var main = document.createElement('span'); main.textContent = 'главная'; bar.appendChild(main);
      }
      var del = document.createElement('button'); del.type = 'button'; del.textContent = '×'; del.title = 'Убрать';
      del.onclick = function () { var b = list(); b.splice(i, 1); save(b); };
      bar.appendChild(del);
      box.appendChild(img); box.appendChild(bar); thumbs.appendChild(box);
    });
  }
  function shrink(file) {
    if (file.type === 'image/gif' || !window.createImageBitmap) return Promise.resolve(file);
    return createImageBitmap(file).then(function (bmp) {
      var k = Math.min(1, 1600 / Math.max(bmp.width, bmp.height));
      var c = document.createElement('canvas');
      c.width = Math.round(bmp.width * k); c.height = Math.round(bmp.height * k);
      var g = c.getContext('2d'); g.fillStyle = '#fff'; g.fillRect(0, 0, c.width, c.height);
      g.drawImage(bmp, 0, 0, c.width, c.height);
      return new Promise(function (res) { c.toBlob(function (b) { res(b || file); }, 'image/jpeg', 0.85); });
    }).catch(function () { return file; });
  }
  function upload(file) {
    return shrink(file).then(function (blob) {
      return fetch('/admin/upload', { method: 'POST', body: blob, credentials: 'same-origin' });
    }).then(function (r) {
      return r.text().then(function (t) {
        if (!r.ok) throw new Error(t || 'Не удалось загрузить');
        return JSON.parse(t).url;
      });
    });
  }
  pick.onchange = function () {
    var files = Array.prototype.slice.call(pick.files || []);
    pick.value = '';
    if (!files.length) return;
    var done = 0, errors = [];
    msg.textContent = 'Загружаю: 0 из ' + files.length + '…';
    files.reduce(function (p, f) {
      return p.then(function () {
        return upload(f).then(function (url) { var b = list(); b.push(url); save(b); })
          .catch(function (e) { errors.push(f.name + ': ' + e.message); })
          .then(function () { done++; msg.textContent = 'Загружаю: ' + done + ' из ' + files.length + '…'; });
      });
    }, Promise.resolve()).then(function () {
      msg.textContent = errors.length ? errors.join('; ') : 'Готово. Не забудьте нажать «Сохранить».';
    });
  };
  area.addEventListener('input', draw);
  draw();
})();
""".trimIndent()
