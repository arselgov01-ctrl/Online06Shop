package ru.online06.server

import io.ktor.http.Cookie
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.html.respondHtml
import io.ktor.server.plugins.origin
import io.ktor.server.request.receiveParameters
import io.ktor.server.response.respondRedirect
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import java.net.URI

const val SESSION_COOKIE = "o06s"
private const val SESSION_DAYS = 14L
private const val DAY_MS = 24L * 60 * 60 * 1000

/** Кто сейчас вошёл (по cookie сессии) или null. */
fun ApplicationCall.currentUser(users: UserStore): User? =
    request.cookies[SESSION_COOKIE]?.takeIf { it.isNotBlank() }?.let { users.userForSession(it) }

fun ApplicationCall.viewer(users: UserStore): Viewer? =
    currentUser(users)?.let { Viewer(it.login, it.isAdmin) }

private fun ApplicationCall.isHttps(): Boolean =
    request.headers["X-Forwarded-Proto"].equals("https", ignoreCase = true)

private fun ApplicationCall.setSessionCookie(token: String, maxAgeSeconds: Int) {
    response.cookies.append(
        Cookie(
            name = SESSION_COOKIE,
            value = token,
            maxAge = maxAgeSeconds,
            path = "/",
            httpOnly = true,
            secure = isHttps(),
            extensions = mapOf("SameSite" to "Lax")
        )
    )
}

/** Адрес клиента: за Caddy настоящий адрес приходит в X-Forwarded-For. */
private fun ApplicationCall.clientIp(): String =
    request.headers["X-Forwarded-For"]?.substringBefore(",")?.trim()?.takeIf { it.isNotEmpty() }
        ?: request.origin.remoteHost

/**
 * Защита от подделки запросов с чужих сайтов (CSRF): браузер при отправке формы
 * добавляет заголовок Origin (или Referer), и хост в нём должен совпасть с адресом сервера.
 * Запросы без этих заголовков (curl, тесты) пропускаются — браузер их всегда присылает.
 */
fun ApplicationCall.isSameOrigin(): Boolean {
    val host = request.headers["Host"] ?: return false
    val source = request.headers["Origin"] ?: request.headers["Referer"] ?: return true
    val sourceHost = runCatching { URI(source).authority }.getOrNull() ?: return false
    return sourceHost.equals(host, ignoreCase = true)
}

/** Вход, регистрация и выход. */
fun Route.authRoutes(users: UserStore) {
    val loginByName = AttemptLimiter(max = 5, windowMs = 10 * 60 * 1000)
    val loginByIp = AttemptLimiter(max = 20, windowMs = 10 * 60 * 1000)
    val registerByIp = AttemptLimiter(max = 10, windowMs = 60 * 60 * 1000)

    get("/login") {
        val viewer = call.viewer(users)
        if (viewer != null) {
            call.respondRedirect("/")
            return@get
        }
        call.respondHtml(HttpStatusCode.OK) { loginPage(null, "", call.request.queryParameters["next"].orEmpty(), emptyList()) }
    }

    post("/login") {
        if (!call.isSameOrigin()) {
            call.respondText("Запрос с чужого сайта отклонён.", status = HttpStatusCode.Forbidden)
            return@post
        }
        val params = call.receiveParameters()
        val login = Credentials.normalizeLogin(params["login"].orEmpty())
        val password = params["password"].orEmpty().take(Credentials.MAX_PASSWORD)
        val next = params["next"].orEmpty()
        val ip = call.clientIp()

        if (loginByName.isBlocked(login) || loginByIp.isBlocked(ip)) {
            call.respondHtml(HttpStatusCode.TooManyRequests) {
                loginPage(null, login, next, listOf("Слишком много попыток входа. Подождите 10 минут и попробуйте снова."))
            }
            return@post
        }

        val found = users.findWithHash(login)
        // Проверяем хэш всегда (даже для несуществующего логина), чтобы не выдавать наличие логина по времени ответа.
        val ok = Passwords.verify(password, found?.second ?: Passwords.dummyHash) && found != null
        if (!ok) {
            loginByName.record(login)
            loginByIp.record(ip)
            call.respondHtml(HttpStatusCode.Unauthorized) { loginPage(null, login, next, listOf("Неверный логин или пароль.")) }
            return@post
        }

        loginByName.reset(login)
        val token = users.createSession(found!!.first.login, SESSION_DAYS * DAY_MS)
        call.setSessionCookie(token, (SESSION_DAYS * 24 * 3600).toInt())
        call.respondRedirect(safeNext(next))
    }

    get("/register") {
        if (call.viewer(users) != null) {
            call.respondRedirect("/")
            return@get
        }
        call.respondHtml(HttpStatusCode.OK) { registerPage(null, "", emptyList()) }
    }

    post("/register") {
        if (!call.isSameOrigin()) {
            call.respondText("Запрос с чужого сайта отклонён.", status = HttpStatusCode.Forbidden)
            return@post
        }
        val params = call.receiveParameters()
        val rawLogin = params["login"].orEmpty()
        val password = params["password"].orEmpty()
        val repeat = params["password2"].orEmpty()
        val login = Credentials.normalizeLogin(rawLogin)
        val ip = call.clientIp()

        if (registerByIp.isBlocked(ip)) {
            call.respondHtml(HttpStatusCode.TooManyRequests) {
                registerPage(null, login, listOf("Слишком много регистраций с этого адреса. Попробуйте позже."))
            }
            return@post
        }

        val errors = Credentials.validateRegistration(rawLogin, password, repeat).toMutableList()
        if (params["consent"] != "1") errors.add("Нужно согласиться на обработку персональных данных.")
        if (errors.isEmpty() && !users.createUser(login, Passwords.hash(password))) {
            errors.add("Этот логин уже занят.")
        }
        if (errors.isNotEmpty()) {
            call.respondHtml(HttpStatusCode.BadRequest) { registerPage(null, login, errors) }
            return@post
        }

        registerByIp.record(ip)
        val token = users.createSession(login, SESSION_DAYS * DAY_MS)
        call.setSessionCookie(token, (SESSION_DAYS * 24 * 3600).toInt())
        call.respondRedirect("/")
    }

    post("/logout") {
        if (!call.isSameOrigin()) {
            call.respondText("Запрос с чужого сайта отклонён.", status = HttpStatusCode.Forbidden)
            return@post
        }
        call.request.cookies[SESSION_COOKIE]?.let { users.deleteSession(it) }
        call.setSessionCookie("", 0)
        call.respondRedirect("/")
    }
}
