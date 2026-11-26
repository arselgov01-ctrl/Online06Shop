package ru.online06.shop

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Класс приложения.
 *
 * @HiltAndroidApp запускает контейнер внедрения зависимостей Hilt.
 * Все провайдеры собраны в пакете `di` — если позже захотите заменить
 * локальные данные на REST API, правки будут только там.
 */
@HiltAndroidApp
class ShopApplication : Application()
