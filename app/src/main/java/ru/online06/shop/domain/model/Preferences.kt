package ru.online06.shop.domain.model

/**
 * Режим темы: по умолчанию следуем за системной настройкой,
 * в профиле можно принудительно включить светлую или тёмную.
 */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

/**
 * Мессенджер по умолчанию для отправки заказа менеджеру.
 * Выбирается в профиле и запоминается.
 */
enum class PreferredMessenger {
    WHATSAPP,
    TELEGRAM,
    MAX
}
