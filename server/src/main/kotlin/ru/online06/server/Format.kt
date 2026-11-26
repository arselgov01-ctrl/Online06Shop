package ru.online06.server

/** Цена с неразрывными пробелами: 12 990 ₽. */
fun formatRubles(value: Long): String =
    value.toString().reversed().chunked(3).joinToString(" ").reversed() + " ₽"
