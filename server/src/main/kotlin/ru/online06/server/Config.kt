package ru.online06.server

import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Настройки сервера. Всё берётся из переменных окружения, пароли в код не вписываются
 * и в репозиторий не попадают.
 *
 *   PORT            порт (по умолчанию 8080)
 *   HOST            адрес прослушивания (по умолчанию 127.0.0.1 — только этот компьютер;
 *                   на боевом сервере за nginx это правильно, 0.0.0.0 — слушать всех)
 *   DB_URL          JDBC-адрес базы (по умолчанию файл ./data/online06 — встроенная H2;
 *                   для PostgreSQL: jdbc:postgresql://localhost:5432/online06)
 *   DB_USER         пользователь базы (по умолчанию sa)
 *   DB_PASSWORD     пароль базы (по умолчанию пустой — для H2 нормально)
 *   ADMIN_USER      логин администратора (по умолчанию admin)
 *   ADMIN_PASSWORD  пароль администратора. Если не задан — при каждом запуске создаётся
 *                   случайный и печатается в консоль.
 */
class ServerConfig(
    val host: String,
    val port: Int,
    val dbUrl: String,
    val dbUser: String,
    val dbPassword: String,
    val adminUser: String,
    val adminPassword: String,
    val passwordWasGenerated: Boolean
) {

    /** Проверка логина и пароля без утечки по времени ответа. */
    fun checkAdmin(user: String, password: String): Boolean {
        val userOk = sameBytes(user, adminUser)
        val passOk = sameBytes(password, adminPassword)
        return userOk && passOk
    }

    private fun sameBytes(a: String, b: String): Boolean =
        MessageDigest.isEqual(a.toByteArray(Charsets.UTF_8), b.toByteArray(Charsets.UTF_8))

    companion object {

        fun fromEnv(env: Map<String, String> = System.getenv()): ServerConfig {
            val givenPassword = env["ADMIN_PASSWORD"]?.takeIf { it.isNotBlank() }
            return ServerConfig(
                host = env["HOST"]?.takeIf { it.isNotBlank() } ?: "127.0.0.1",
                port = env["PORT"]?.toIntOrNull() ?: 8080,
                dbUrl = env["DB_URL"]?.takeIf { it.isNotBlank() } ?: "jdbc:h2:file:./data/online06",
                dbUser = env["DB_USER"] ?: "sa",
                dbPassword = env["DB_PASSWORD"] ?: "",
                adminUser = env["ADMIN_USER"]?.takeIf { it.isNotBlank() } ?: "admin",
                adminPassword = givenPassword ?: randomPassword(),
                passwordWasGenerated = givenPassword == null
            )
        }

        private fun randomPassword(length: Int = 16): String {
            val alphabet = "abcdefghijkmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789"
            val random = SecureRandom()
            return buildString { repeat(length) { append(alphabet[random.nextInt(alphabet.length)]) } }
        }
    }
}
