package ru.online06.shop.util

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import ru.online06.shop.AppConfig

/**
 * Результат отправки заказа менеджеру.
 * Экран показывает подсказку в зависимости от того, что произошло.
 */
enum class SendResult {
    /** Мессенджер открылся, текст уже внутри ссылки (WhatsApp). */
    OPENED,

    /** Мессенджер открылся, текст скопирован в буфер — нужно вставить вручную. */
    COPIED_AND_OPENED,

    /** Приложение не установлено — открыли ссылку в браузере. */
    OPENED_IN_BROWSER,

    /** Отправить не удалось: нет ни приложения, ни браузера. */
    FAILED
}

/**
 * Отправка заказа менеджеру через мессенджеры.
 *
 * Ничего не отправляет на сервер: только открывает приложение с готовым текстом.
 * WhatsApp передаёт текст прямо в ссылке https://wa.me/, Telegram и Max
 * не умеют принимать текст в ссылке, поэтому он кладётся в буфер обмена.
 *
 * Требуется Activity-контекст (из композабла приходит именно он).
 */
object MessengerSender {

    /** Пакеты WhatsApp — официальный клиент и его бизнес-версия. */
    private val WHATSAPP_PACKAGES = listOf("com.whatsapp", "com.whatsapp.w4b")

    /** Пакеты Telegram — обычный и веб-версия. */
    private val TELEGRAM_PACKAGES = listOf("org.telegram.messenger", "org.telegram.messenger.web")

    /** Пакет мессенджера Max. */
    private const val MAX_PACKAGE = "ru.oneme.app"

    /** Кладёт текст в буфер обмена. */
    fun copyToClipboard(context: Context, text: String, label: String = "Онлайн 06") {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        manager.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    /** Открывает ссылку в браузере. */
    fun openInBrowser(context: Context, url: String): Boolean = try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }

    /**
     * WhatsApp: текст передаётся прямо в ссылке, поэтому ничего копировать не нужно.
     * Если клиент WhatsApp не установлен — открываем ссылку в браузере:
     * WhatsApp Web продолжит диалог в браузере.
     */
    fun sendWhatsApp(context: Context, text: String): SendResult {
        val phone = PhoneMask.forWhatsApp(AppConfig.MANAGER_WHATSAPP_PHONE)
        val url = "https://wa.me/$phone?text=${Uri.encode(text)}"

        return when (openFirstInstalled(context, WHATSAPP_PACKAGES, url)) {
            true -> SendResult.OPENED
            false -> if (openInBrowser(context, url)) SendResult.OPENED_IN_BROWSER else SendResult.FAILED
        }
    }

    /**
     * Telegram: открывает чат с менеджером и копирует текст в буфер обмена.
     * Ссылка на чат — https://t.me/<username> из AppConfig.
     */
    fun sendTelegram(context: Context, text: String): SendResult {
        copyToClipboard(context, text)
        val url = "https://t.me/" + AppConfig.MANAGER_TELEGRAM_USERNAME.removePrefix("@")

        return when (openFirstInstalled(context, TELEGRAM_PACKAGES, url)) {
            true -> SendResult.COPIED_AND_OPENED
            false -> if (openInBrowser(context, url)) SendResult.OPENED_IN_BROWSER else SendResult.FAILED
        }
    }

    /**
     * Max: открывает чат по ссылке из AppConfig, текст кладёт в буфер обмена.
     */
    fun sendMax(context: Context, text: String): SendResult {
        copyToClipboard(context, text)
        return if (openFirstInstalled(context, listOf(MAX_PACKAGE), AppConfig.MANAGER_MAX_URL)) {
            SendResult.COPIED_AND_OPENED
        } else if (openInBrowser(context, AppConfig.MANAGER_MAX_URL)) {
            SendResult.OPENED_IN_BROWSER
        } else {
            SendResult.FAILED
        }
    }

    /** Отправляет выбранным мессенджером. */
    fun send(context: Context, messenger: ru.online06.shop.domain.model.PreferredMessenger, text: String): SendResult =
        when (messenger) {
            ru.online06.shop.domain.model.PreferredMessenger.WHATSAPP -> sendWhatsApp(context, text)
            ru.online06.shop.domain.model.PreferredMessenger.TELEGRAM -> sendTelegram(context, text)
            ru.online06.shop.domain.model.PreferredMessenger.MAX -> sendMax(context, text)
        }

    /**
     * Пробует открыть ссылку в одном из приложений по имени пакета.
     * Список разрешённых пакетов объявлен в AndroidManifest в блоке <queries>.
     */
    private fun openFirstInstalled(context: Context, packages: List<String>, url: String): Boolean {
        val packageManager = context.packageManager
        for (packageName in packages) {
            if (packageManager.getLaunchIntentForPackage(packageName) == null) continue

            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply { setPackage(packageName) }
            return try {
                context.startActivity(intent)
                true
            } catch (_: ActivityNotFoundException) {
                continue
            }
        }
        return false
    }
}
