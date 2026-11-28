package ru.online06.server

import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.application.log
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.UserIdPrincipal
import io.ktor.server.auth.basic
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
    loadSeed()?.let { store.seedIfEmpty(it) }

    println("==============================================================")
    println(" Онлайн 06 — сервер запущен: http://${config.host}:${config.port}")
    println(" Админка:  http://${config.host}:${config.port}/admin")
    println(" Логин:    ${config.adminUser}")
    if (config.passwordWasGenerated) {
        println(" Пароль:   ${config.adminPassword}   (создан на этот запуск;")
        println("           чтобы задать свой — переменная окружения ADMIN_PASSWORD)")
    } else {
        println(" Пароль:   задан переменной окружения ADMIN_PASSWORD")
    }
    println("==============================================================")

    embeddedServer(Netty, port = config.port, host = config.host) {
        module(config, store)
    }.start(wait = true)
}

/** Сборка приложения Ktor: плагины и маршруты. Вынесено отдельно, чтобы можно было тестировать. */
fun Application.module(config: ServerConfig, store: CatalogStore) {
    install(ContentNegotiation) {
        json(AppJson)
    }

    install(StatusPages) {
        exception<Throwable> { call, cause ->
            call.application.log.error("Необработанная ошибка", cause)
            call.respondText("Внутренняя ошибка сервера", status = HttpStatusCode.InternalServerError)
        }
    }

    install(Authentication) {
        basic("admin") {
            realm = "Online06 admin"
            validate { credentials ->
                if (config.checkAdmin(credentials.name, credentials.password)) {
                    UserIdPrincipal(credentials.name)
                } else {
                    null
                }
            }
        }
    }

    routing {
        publicRoutes(store)
        siteRoutes(store)
        adminRoutes(store)
    }
}

/** Начальный каталог (30 товаров из приложения). Нужен только для первого запуска с пустой базой. */
private fun loadSeed(): CatalogResponse? {
    val stream = CatalogStore::class.java.getResourceAsStream("/seed/catalog.json") ?: return null
    val text = stream.use { it.readBytes().toString(Charsets.UTF_8) }
    return AppJson.decodeFromString(CatalogResponse.serializer(), text)
}
