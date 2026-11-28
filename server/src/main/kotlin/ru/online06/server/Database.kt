package ru.online06.server

import java.sql.Connection
import java.sql.DriverManager

/**
 * Тонкая обёртка над JDBC. Одно соединение на одну операцию: для магазина с десятками
 * заказов в день этого достаточно. Когда нагрузка вырастет, сюда добавляется пул (HikariCP).
 */
class Database(
    private val url: String,
    private val user: String,
    private val password: String
) {

    /** Выполняет блок в транзакции: успех — commit, исключение — откат и проброс ошибки. */
    fun <T> tx(block: (Connection) -> T): T =
        DriverManager.getConnection(url, user, password).use { connection ->
            connection.autoCommit = false
            try {
                val result = block(connection)
                connection.commit()
                result
            } catch (e: Throwable) {
                connection.rollback()
                throw e
            }
        }

    /** Создаёт таблицы, если их ещё нет. Запросы подходят и для H2, и для PostgreSQL. */
    fun createSchema() {
        tx { connection ->
            for (sql in SCHEMA) {
                connection.createStatement().use { it.execute(sql) }
            }
        }
    }

    private companion object {
        val SCHEMA = listOf(
            """
            CREATE TABLE IF NOT EXISTS categories (
                slug VARCHAR(64) PRIMARY KEY,
                title VARCHAR(200) NOT NULL,
                short_description VARCHAR(500) NOT NULL,
                sort_order INTEGER NOT NULL
            )
            """.trimIndent(),
            """
            CREATE TABLE IF NOT EXISTS products (
                id VARCHAR(64) PRIMARY KEY,
                name VARCHAR(300) NOT NULL,
                category VARCHAR(64) NOT NULL,
                price BIGINT NOT NULL,
                old_price BIGINT,
                description TEXT NOT NULL,
                specs_json TEXT NOT NULL,
                images_json TEXT NOT NULL,
                stock INTEGER NOT NULL,
                popular BOOLEAN NOT NULL,
                created_at BIGINT NOT NULL
            )
            """.trimIndent(),
            // Аккаунты: логин в нижнем регистре, пароль — только хэш PBKDF2.
            """
            CREATE TABLE IF NOT EXISTS users (
                login VARCHAR(64) PRIMARY KEY,
                password_hash VARCHAR(255) NOT NULL,
                role VARCHAR(16) NOT NULL,
                created_at BIGINT NOT NULL
            )
            """.trimIndent(),
            // Сессии входа: хранится SHA-256 от токена из cookie.
            """
            CREATE TABLE IF NOT EXISTS sessions (
                token_hash VARCHAR(64) PRIMARY KEY,
                login VARCHAR(64) NOT NULL,
                expires_at BIGINT NOT NULL
            )
            """.trimIndent(),
            // Служебные числа: сейчас хранится только revision — версия каталога.
            """
            CREATE TABLE IF NOT EXISTS meta (
                meta_key VARCHAR(64) PRIMARY KEY,
                meta_value BIGINT NOT NULL
            )
            """.trimIndent()
        )
    }
}
