package ru.online06.server

import java.security.MessageDigest
import java.security.SecureRandom
import java.sql.SQLException
import java.util.Base64

/** Пользователи и их сессии входа. В базе хранится только хэш токена сессии, не сам токен. */
class UserStore(private val db: Database, private val now: () -> Long = { System.currentTimeMillis() }) {

    private val random = SecureRandom()

    /** false — такой логин уже занят. */
    fun createUser(login: String, passwordHash: String, role: Role = Role.USER): Boolean =
        try {
            db.tx { c ->
                val exists = c.prepareStatement("SELECT 1 FROM users WHERE login = ?").use { st ->
                    st.setString(1, login)
                    st.executeQuery().use { it.next() }
                }
                if (exists) {
                    false
                } else {
                    c.prepareStatement("INSERT INTO users (login, password_hash, role, created_at) VALUES (?, ?, ?, ?)").use { st ->
                        st.setString(1, login)
                        st.setString(2, passwordHash)
                        st.setString(3, role.name)
                        st.setLong(4, now())
                        st.executeUpdate()
                    }
                    true
                }
            }
        } catch (e: SQLException) {
            false // два запроса одновременно заняли один логин: проиграл второй
        }

    /** Пользователь и его хэш пароля, либо null. */
    fun findWithHash(login: String): Pair<User, String>? = db.tx { c ->
        c.prepareStatement("SELECT password_hash, role FROM users WHERE login = ?").use { st ->
            st.setString(1, login)
            st.executeQuery().use { rs ->
                if (rs.next()) User(login, parseRole(rs.getString("role"))) to rs.getString("password_hash") else null
            }
        }
    }

    /** Создаёт администратора или приводит существующего к паролю из настроек сервера. */
    fun ensureAdmin(login: String, password: String) {
        val hash = Passwords.hash(password)
        val updated = db.tx { c ->
            c.prepareStatement("UPDATE users SET password_hash = ?, role = ? WHERE login = ?").use { st ->
                st.setString(1, hash)
                st.setString(2, Role.ADMIN.name)
                st.setString(3, login)
                st.executeUpdate()
            }
        }
        if (updated == 0) createUser(login, hash, Role.ADMIN)
    }

    /** Новая сессия на [ttlMs] миллисекунд. Возвращает токен для cookie. */
    fun createSession(login: String, ttlMs: Long): String {
        val token = ByteArray(32).also { random.nextBytes(it) }
            .let { Base64.getUrlEncoder().withoutPadding().encodeToString(it) }
        db.tx { c ->
            c.prepareStatement("DELETE FROM sessions WHERE expires_at < ?").use { st ->
                st.setLong(1, now())
                st.executeUpdate()
            }
            c.prepareStatement("INSERT INTO sessions (token_hash, login, expires_at) VALUES (?, ?, ?)").use { st ->
                st.setString(1, sha256(token))
                st.setString(2, login)
                st.setLong(3, now() + ttlMs)
                st.executeUpdate()
            }
        }
        return token
    }

    fun userForSession(token: String): User? = db.tx { c ->
        c.prepareStatement(
            "SELECT u.login, u.role FROM sessions s JOIN users u ON u.login = s.login " +
                "WHERE s.token_hash = ? AND s.expires_at > ?"
        ).use { st ->
            st.setString(1, sha256(token))
            st.setLong(2, now())
            st.executeQuery().use { rs ->
                if (rs.next()) User(rs.getString("login"), parseRole(rs.getString("role"))) else null
            }
        }
    }

    fun deleteSession(token: String) {
        db.tx { c ->
            c.prepareStatement("DELETE FROM sessions WHERE token_hash = ?").use { st ->
                st.setString(1, sha256(token))
                st.executeUpdate()
            }
        }
    }

    private fun parseRole(value: String?): Role = Role.entries.firstOrNull { it.name == value } ?: Role.USER

    private fun sha256(text: String): String =
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
}
