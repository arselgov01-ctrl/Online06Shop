package ru.online06.server

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AuthTest {

    private var clock = 1_000_000L
    private var n = 0

    private fun newUsers(): UserStore {
        n += 1
        val db = Database("jdbc:h2:mem:auth${System.nanoTime()}_$n;DB_CLOSE_DELAY=-1", "sa", "")
        db.createSchema()
        return UserStore(db) { clock }
    }

    @Test fun passwordHashing() {
        val h = Passwords.hash("секрет-12345")
        assertTrue(h.startsWith("pbkdf2:"))
        assertTrue(Passwords.verify("секрет-12345", h))
        assertFalse(Passwords.verify("секрет-12346", h))
        assertFalse(Passwords.verify("x", "мусор"))
        assertTrue(Passwords.hash("a") != Passwords.hash("a")) // у каждого своя соль
    }

    @Test fun registrationValidation() {
        assertEquals(0, Credentials.validateRegistration("Ivan_01", "password1", "password1").size)
        assertTrue(Credentials.validateRegistration("ив", "password1", "password1").isNotEmpty())
        assertTrue(Credentials.validateRegistration("ivan", "short", "short").isNotEmpty())
        assertTrue(Credentials.validateRegistration("ivan", "password1", "password2").isNotEmpty())
        assertEquals("ivan", Credentials.normalizeLogin("  IVAN "))
    }

    @Test fun limiter() {
        var now = 0L
        val l = AttemptLimiter(3, 1000) { now }
        repeat(3) { l.record("k") }
        assertTrue(l.isBlocked("k"))
        assertFalse(l.isBlocked("other"))
        now = 1500
        assertFalse(l.isBlocked("k"))
        repeat(3) { l.record("k") }
        l.reset("k")
        assertFalse(l.isBlocked("k"))
    }

    @Test fun safeNextOnlyLocal() {
        assertEquals("/admin/products", safeNext("/admin/products"))
        assertEquals("/", safeNext("//evil.com"))
        assertEquals("/", safeNext("https://evil.com"))
        assertEquals("/", safeNext(null))
    }

    @Test fun usersAndSessions() {
        val users = newUsers()
        assertTrue(users.createUser("ivan", Passwords.hash("password1")))
        assertFalse(users.createUser("ivan", Passwords.hash("other")))
        val (user, hash) = assertNotNull(users.findWithHash("ivan"))
        assertEquals(Role.USER, user.role)
        assertTrue(Passwords.verify("password1", hash))
        assertNull(users.findWithHash("nobody"))

        val token = users.createSession("ivan", 1000)
        assertEquals("ivan", users.userForSession(token)?.login)
        assertNull(users.userForSession("wrong-token"))
        clock += 2000
        assertNull(users.userForSession(token)) // истекла
        val t2 = users.createSession("ivan", 1000)
        users.deleteSession(t2)
        assertNull(users.userForSession(t2))
    }

    @Test fun adminFromSettings() {
        val users = newUsers()
        users.ensureAdmin("boss", "first-password")
        assertTrue(assertNotNull(users.findWithHash("boss")).first.isAdmin)
        users.ensureAdmin("boss", "second-password") // смена пароля в настройках
        val hash = assertNotNull(users.findWithHash("boss")).second
        assertTrue(Passwords.verify("second-password", hash))
        assertFalse(Passwords.verify("first-password", hash))
    }
}
