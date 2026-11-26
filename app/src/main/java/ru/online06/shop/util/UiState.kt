package ru.online06.shop.util

/**
 * Универсальное состояние экрана.
 * Один и тот же тип используется на всех экранах, поэтому у приложения
 * единый вид загрузки, пустого состояния и ошибки.
 */
sealed interface UiState<out T> {

    /** Идёт загрузка данных. */
    data object Loading : UiState<Nothing>

    /** Данные получены, но их нет (например, пустая корзина или поиск без результатов). */
    data object Empty : UiState<Nothing>

    /** Ошибка: сообщение показываем пользователю, кнопка «Повторить» перезапускает загрузку. */
    data class Error(val message: String) : UiState<Nothing>

    /** Данные загружены — можно рисовать список. */
    data class Success<T>(val data: T) : UiState<T>
}

/** Текст по умолчанию для ошибок (используется, если исключение не содержит внятного сообщения). */
const val DEFAULT_ERROR_MESSAGE: String = "Не удалось загрузить данные. Проверьте приложение и попробуйте снова."

/** Превращает исключение в понятный текст для пользователя. */
fun Throwable.toUserMessage(): String =
    message?.takeIf { it.isNotBlank() } ?: DEFAULT_ERROR_MESSAGE
