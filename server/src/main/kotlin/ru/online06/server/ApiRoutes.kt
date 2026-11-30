package ru.online06.server

import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respondBytes
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get

/** Публичная часть: то, что видят приложение и сайт. Здесь нет ничего, требующего пароля. */
fun Route.publicRoutes(store: CatalogStore, uploads: UploadStore) {

    // Проверка «сервер жив» — для мониторинга и nginx.
    get("/api/health") {
        call.respondText("ok")
    }

    /**
     * Каталог целиком: категории и товары. Формат тот же, что у assets/products.json
     * (плюс revision и categories), поэтому приложение читает его без переделок.
     *
     * Заголовок X-Revision, который отправляет приложение, пока намеренно игнорируется:
     * ответ 304 приложение сейчас не умеет обрабатывать. Когда научим — добавим.
     */
    get("/api/catalog") {
        call.response.header("Cache-Control", "no-cache")
        // Загруженные на сайт картинки хранятся как «/uploads/…»; приложению нужен полный адрес.
        val proto = call.request.headers["X-Forwarded-Proto"]?.substringBefore(',')?.trim()
            ?.takeIf { it == "https" || it == "http" } ?: "http"
        val host = call.request.headers["Host"].orEmpty()
        val origin = "$proto://$host"
        val catalog = store.catalog()
        call.respond(
            catalog.copy(products = catalog.products.map { p ->
                p.copy(images = p.images.map { UploadStore.absolute(it, origin) })
            })
        )
    }

    // Картинки товаров, загруженные в админке. Имена случайные и не меняются — кэшируем надолго.
    get("/uploads/{name}") {
        val file = uploads.file(call.parameters["name"].orEmpty())
        if (file == null) {
            call.respondText("Не найдено", status = HttpStatusCode.NotFound)
        } else {
            call.response.header("Cache-Control", "public, max-age=31536000, immutable")
            call.response.header("X-Content-Type-Options", "nosniff")
            call.respondBytes(file.readBytes(), ContentType.parse(UploadStore.contentType(file.name)))
        }
    }

    // Стили админки лежат в коде, чтобы сервер запускался одним файлом.
    get("/static/admin.css") {
        call.respondText(ADMIN_CSS, ContentType.Text.CSS)
    }
}

/**
 * Стили в цветах приложения (app/.../ui/theme/Color.kt): зелёный бренд, фуксия для акцентов,
 * светлая и тёмная темы. Шрифт системный, как и в приложении.
 */
private val ADMIN_CSS = """
:root {
  --bg: #F6F7F9; --surface: #FFFFFF; --surface2: #ECEFF2; --outline: #C6CBD3;
  --text: #16181C; --muted: #6A7078;
  --green: #0E8A3E; --green-dark: #0B6E31; --green-bg: #C6F1D3;
  --fuchsia: #E0119B; --danger: #C4281C;
}
@media (prefers-color-scheme: dark) {
  :root {
    --bg: #121417; --surface: #1A1D21; --surface2: #23272C; --outline: #3A4048;
    --text: #F2F4F6; --muted: #A2A9B2;
    --green: #3FCE82; --green-dark: #2FB56E; --green-bg: #0F4F2A;
    --fuchsia: #F65BC6; --danger: #FF8A80;
  }
}
* { box-sizing: border-box; }
body { margin: 0; background: var(--bg); color: var(--text);
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
  font-size: 15px; line-height: 1.45; }
.topbar { display: flex; align-items: baseline; gap: 16px; flex-wrap: wrap; padding: 12px 20px;
  background: var(--green); color: #fff; }
.brand { font-weight: 700; font-size: 20px; }
.brand-sub { opacity: .85; margin-right: auto; }
.nav { color: #fff; text-decoration: none; padding: 4px 10px; border-radius: 8px; }
.nav.active, .nav:hover { background: rgba(255,255,255,.2); }
.container { max-width: 1100px; margin: 0 auto; padding: 20px; }
h1 { font-size: 24px; margin: 0 0 16px; }
h2 { font-size: 19px; margin: 28px 0 12px; }
.toolbar { display: flex; align-items: center; justify-content: space-between; gap: 12px; flex-wrap: wrap; }
.flash { background: var(--green-bg); color: var(--text); border-radius: 12px; padding: 10px 14px; margin-bottom: 16px; }
.errors { background: color-mix(in srgb, var(--danger) 14%, var(--surface)); border: 1px solid var(--danger);
  border-radius: 12px; padding: 4px 14px; margin-bottom: 16px; }
.btn { display: inline-block; border: 1px solid var(--outline); background: var(--surface); color: var(--text);
  border-radius: 10px; padding: 8px 14px; font: inherit; font-weight: 600; text-decoration: none; cursor: pointer; }
.btn:hover { background: var(--surface2); }
.btn.primary { background: var(--green); border-color: var(--green); color: #fff; }
.btn.primary:hover { background: var(--green-dark); }
.btn.danger { color: var(--danger); }
.btn.small { padding: 4px 10px; font-size: 13px; }
table.grid { width: 100%; border-collapse: collapse; background: var(--surface); border-radius: 12px; overflow: hidden; }
.grid th, .grid td { text-align: left; padding: 10px 12px; border-bottom: 1px solid var(--surface2); vertical-align: middle; }
.grid th { background: var(--surface2); color: var(--muted); font-size: 13px; font-weight: 600; }
.grid td.actions { white-space: nowrap; text-align: right; }
form.inline { display: inline; margin-left: 6px; }
code { background: var(--surface2); padding: 1px 6px; border-radius: 6px; font-size: 13px; }
.card { background: var(--surface); border-radius: 16px; padding: 20px; max-width: 760px; }
.field { margin-bottom: 14px; flex: 1; }
.field label { display: block; font-weight: 600; margin-bottom: 4px; }
.field.check label { font-weight: 500; }
.hint { color: var(--muted); font-size: 13px; margin-top: 3px; }
.static { padding: 6px 0; }
.row { display: flex; gap: 14px; flex-wrap: wrap; }
.row .field { min-width: 150px; }
input[type=text], input[type=number], select, textarea { width: 100%; padding: 9px 11px; font: inherit;
  color: var(--text); background: var(--bg); border: 1px solid var(--outline); border-radius: 10px; }
input:focus, select:focus, textarea:focus { outline: 2px solid var(--green); border-color: var(--green); }
.buttons { display: flex; gap: 10px; margin-top: 8px; }
.thumbs { display: flex; flex-wrap: wrap; gap: 10px; margin-bottom: 10px; }
.thumb { width: 110px; border: 1px solid var(--outline); border-radius: 12px; overflow: hidden; background: var(--bg); }
.thumb img { display: block; width: 110px; height: 110px; object-fit: cover; }
.thumb-bar { display: flex; justify-content: space-between; align-items: center; padding: 3px 6px; font-size: 12px; color: var(--muted); }
.thumb-bar button { border: 0; background: transparent; color: var(--text); font-size: 18px; line-height: 1; cursor: pointer; padding: 2px 6px; }
.uploader a.hint { display: inline-block; margin: 8px 0; }
@media (max-width: 700px) {
  .grid th:nth-child(1), .grid td:nth-child(1), .grid th:nth-child(5), .grid td:nth-child(5),
  .grid th:nth-child(6), .grid td:nth-child(6) { display: none; }
}
""".trimIndent()
