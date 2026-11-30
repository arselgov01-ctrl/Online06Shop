package ru.online06.server

import java.io.File
import java.security.SecureRandom

/**
 * Загруженные в админке картинки товаров лежат в обычной папке на диске сервера
 * (переменная UPLOAD_DIR, по умолчанию ./data/uploads) и отдаются по адресу /uploads/<имя>.
 *
 * Безопасность: тип файла определяется по его содержимому, а не по имени и не по заголовкам
 * от браузера; имя на диске создаём сами (случайное), поэтому подсунуть путь или скрипт нельзя.
 * SVG и другие «активные» форматы не принимаются.
 */
class UploadStore(private val dir: File) {

    init {
        dir.mkdirs()
    }

    /** Сохраняет картинку. Возвращает адрес вида /uploads/<имя> или null, если это не картинка. */
    fun save(bytes: ByteArray): String? {
        if (bytes.isEmpty() || bytes.size > MAX_BYTES) return null
        val ext = detectExtension(bytes) ?: return null
        val name = randomName() + "." + ext
        File(dir, name).writeBytes(bytes)
        return PREFIX + name
    }

    /** Файл по имени из адреса; null, если имя не наше или файла нет. */
    fun file(name: String): File? {
        if (!NAME.matches(name)) return null
        val f = File(dir, name)
        return if (f.isFile) f else null
    }

    companion object {
        const val PREFIX = "/uploads/"
        const val MAX_BYTES = 15 * 1024 * 1024
        private val NAME = Regex("^[a-f0-9]{32}\\.(jpg|png|gif|webp)$")

        fun isUploadPath(url: String): Boolean =
            url.startsWith(PREFIX) && NAME.matches(url.removePrefix(PREFIX))

        fun contentType(name: String): String = when (name.substringAfterLast('.')) {
            "jpg" -> "image/jpeg"
            "png" -> "image/png"
            "gif" -> "image/gif"
            "webp" -> "image/webp"
            else -> "application/octet-stream"
        }

        /** Расширение по первым байтам файла (JPEG, PNG, GIF, WebP) или null. */
        fun detectExtension(b: ByteArray): String? {
            fun at(i: Int) = if (i < b.size) b[i].toInt() and 0xFF else -1
            return when {
                at(0) == 0xFF && at(1) == 0xD8 && at(2) == 0xFF -> "jpg"
                at(0) == 0x89 && at(1) == 0x50 && at(2) == 0x4E && at(3) == 0x47 -> "png"
                at(0) == 0x47 && at(1) == 0x49 && at(2) == 0x46 && at(3) == 0x38 -> "gif"
                at(0) == 0x52 && at(1) == 0x49 && at(2) == 0x46 && at(3) == 0x46 &&
                    at(8) == 0x57 && at(9) == 0x45 && at(10) == 0x42 && at(11) == 0x50 -> "webp"
                else -> null
            }
        }

        private fun randomName(): String {
            val bytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
            return bytes.joinToString("") { "%02x".format(it) }
        }

        /** Относительные адреса картинок → полные (для приложения, которому нужен https://…). */
        fun absolute(url: String, origin: String): String =
            if (url.startsWith("/")) origin + url else url
    }
}
