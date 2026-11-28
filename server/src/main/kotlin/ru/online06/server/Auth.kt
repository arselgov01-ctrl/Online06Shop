package ru.online06.server

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Пароли и проверка данных для входа. Пароли нигде не хранятся в открытом виде:
 * в базе лежит только «отпечаток» PBKDF2 (210 000 повторов, у каждого пароля своя соль).
 * Используется стандартная библиотека Java, внешние зависимости не нужны.
 */
object Passwords {
    private const val ITERATIONS = 210_000
    private const val KEY_BITS = 256
    private val random = SecureRandom()
    private val b64 = Base64.getEncoder().withoutPadding()
    private val unb64 = Base64.getDecoder()

    /** Формат: pbkdf2:повторы:соль:отпечаток (двоеточие в base64 не встречается). */
    fun hash(password: String): String {
        val salt = ByteArray(16).also { random.nextBytes(it) }
        val key = derive(password, salt, ITERATIONS)
        return "pbkdf2:$ITERATIONS:${b64.encodeToString(salt)}:${b64.encodeToString(key)}"
    }

    fun verify(password: String, stored: String): Boolean {
        val parts = stored.split(":")
        if (parts.size != 4 || parts[0] != "pbkdf2") return false
        val iterations = parts[1].toIntOrNull()?.takeIf { it in 1..5_000_000 } ?: return false
        return try {
            val salt = unb64.decode(parts[2])
            val expected = unb64.decode(parts[3])
            MessageDigest.isEqual(derive(password, salt, iterations), expected)
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    /** Отпечаток-пустышка: проверяем его, когда логина нет, чтобы время ответа не выдавало, есть ли такой логин. */
    val dummyHash: String by lazy { hash("dummy-password-for-timing") }

    private fun derive(password: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }
}

enum class Role { USER, ADMIN }

data class User(val login: String, val role: Role) {
    val isAdmin: Boolean get() = role == Role.ADMIN
}

object Credentials {
    private val LOGIN_REGEX = Regex("^[a-z0-9][a-z0-9_.-]{2,31}$")
    const val MIN_PASSWORD = 8
    const val MAX_PASSWORD = 128

    /** Логины не различают регистр: «Ivan» и «ivan» — один и тот же. */
    fun normalizeLogin(raw: String): String = raw.trim().lowercase()

    fun validateRegistration(rawLogin: String, password: String, repeat: String): List<String> {
        val errors = mutableListOf<String>()
        if (!LOGIN_REGEX.matches(normalizeLogin(rawLogin))) {
            errors.add("Логин: 3–32 символа, латинские буквы, цифры, точка, дефис или подчёркивание.")
        }
        if (password.length < MIN_PASSWORD) errors.add("Пароль слишком короткий: минимум $MIN_PASSWORD символов.")
        if (password.length > MAX_PASSWORD) errors.add("Пароль слишком длинный: максимум $MAX_PASSWORD символов.")
        if (password != repeat) errors.add("Пароли не совпадают.")
        return errors
    }
}

/** Ограничитель попыток: не больше [max] за [windowMs] миллисекунд на один ключ (логин или адрес). */
class AttemptLimiter(
    private val max: Int,
    private val windowMs: Long,
    private val now: () -> Long = { System.currentTimeMillis() }
) {
    private val hits = HashMap<String, ArrayDeque<Long>>()

    @Synchronized
    fun isBlocked(key: String): Boolean {
        val queue = hits[key] ?: return false
        val limit = now() - windowMs
        while (queue.isNotEmpty() && queue.first() < limit) queue.removeFirst()
        if (queue.isEmpty()) {
            hits.remove(key)
            return false
        }
        return queue.size >= max
    }

    @Synchronized
    fun record(key: String) {
        hits.getOrPut(key) { ArrayDeque() }.addLast(now())
    }

    @Synchronized
    fun reset(key: String) {
        hits.remove(key)
    }
}

/** Возвращаться после входа можно только на страницы этого же сайта. */
fun safeNext(next: String?): String =
    if (next != null && next.startsWith("/") && !next.startsWith("//") && !next.contains("\\") && !next.contains("\n")) next else "/"
