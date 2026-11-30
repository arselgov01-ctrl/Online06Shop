package ru.online06.server

import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.application.log
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respondText
import io.ktor.server.routing.routing

fun main() {
    val config = ServerConfig.fromEnv()

    val database = Database(config.dbUrl, config.dbUser, config.dbPassword)
    database.createSchema()
    val store = CatalogStore(database)
    val users = UserStore(database)
    users.ensureAdmin(config.adminUser, config.adminPassword)
    loadSeed()?.let { store.seedIfEmpty(it) }

    println("==============================================================")
    println(" Онлайн 06 — сервер запущен: http://${config.host}:${config.port}")
    println(" Вход:     http://${config.host}:${config.port}/login (админ-функции появятся после входа)")
    println(" Логин:    ${config.adminUser}")
    if (config.passwordWasGenerated) {
        println(" Пароль:   ${config.adminPassword}   (создан на этот запуск;")
        println("           чтобы задать свой — переменная окружения ADMIN_PASSWORD)")
    } else {
        println(" Пароль:   задан переменной окружения ADMIN_PASSWORD")
    }
    println("==============================================================")

    val uploads = UploadStore(java.io.File(System.getenv("UPLOAD_DIR")?.takeIf { it.isNotBlank() } ?: "./data/uploads"))

    embeddedServer(Netty, port = config.port, host = config.host) {
        module(store, users, uploads)
    }.start(wait = true)
}

/** Сборка приложения Ktor: плагины и маршруты. Вынесено отдельно, чтобы можно было тестировать. */
fun Application.module(
    store: CatalogStore,
    users: UserStore,
    uploads: UploadStore = UploadStore(java.io.File("./data/uploads"))
) {
    install(ContentNegotiation) {
        json(AppJson)
    }

    install(StatusPages) {
        exception<Throwable> { call, cause ->
            call.application.log.error("Необработанная ошибка", cause)
            call.respondText("Внутренняя ошибка сервера", status = HttpStatusCode.InternalServerError)
        }
    }

    routing {
        publicRoutes(store, uploads)
        authRoutes(users)
        siteRoutes(store, users)
        adminRoutes(store, users, uploads)
    }
}

/** Начальный каталог (30 товаров из приложения). Нужен только для первого запуска с пустой базой. */
private fun loadSeed(): CatalogResponse? {
    val stream = CatalogStore::class.java.getResourceAsStream("/seed/catalog.json") ?: return null
    val text = stream.use { it.readBytes().toString(Charsets.UTF_8) }
    return AppJson.decodeFromString(CatalogResponse.serializer(), text)
}
