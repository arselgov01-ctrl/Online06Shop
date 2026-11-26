package ru.online06.shop.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent

/**
 * «Поделиться» через системное окно Android (Intent.ACTION_SEND).
 *
 * Никаких сторонних библиотек: не нужен ни сервис Google, ни ключи.
 * Если приложение-получатель не нашлось — вызывающий код показывает
 * понятное сообщение через snackbar.
 */
object ShareIntent {

    /**
     * Открывает системное окно «Поделиться».
     *
     * @param text текст для отправки
     * @param title заголовок окна выбора приложения
     * @return true — окно открылось, false — приложения для отправки нет
     */
    fun share(context: Context, text: String, title: String): Boolean {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            putExtra(Intent.EXTRA_TITLE, title)
        }
        return try {
            context.startActivity(Intent.createChooser(intent, title))
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

}
