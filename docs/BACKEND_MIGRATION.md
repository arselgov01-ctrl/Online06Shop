# Онлайн 06 — подключение реального сервера вместо локальных данных

Архитектура проекта построена так, чтобы замена источника данных не затронула интерфейс.
Экраны и ViewModel знают только интерфейсы из `domain/repository`. Реализация выбирается
в **одном файле** — `di/DataModule.kt`.

```
ViewModel → ProductRepository (интерфейс) → LocalProductRepository  (assets/products.json) ← сейчас
                                          → RemoteProductRepository (REST API)        ← после подключения
```

---

> **Обновление.** Шаги 2–3 ниже уже выполнены: `di/RemoteModule.kt` создан, а выбор между локальными
> данными и сервером делается одной настройкой `AppConfig.USE_REMOTE_DATA` (по умолчанию `false`).
> Адрес сервера — `AppConfig.API_BASE_URL`. Сам сервер лежит в папке `server/` (см. `server/README.md`).
> Ниже оставлено подробное описание формата запросов и ответов.

## 1. Что уже готово в проекте

Серверный слой написан и лежит в `data/remote/`, но **не активирован**:

| Файл | Содержимое |
| --- | --- |
| `data/remote/ShopApi.kt` | Retrofit-интерфейс + DTO (`CatalogResponseDto`, `ProductDto`, `CreateOrderRequestDto`) |
| `data/remote/RemoteMappers.kt` | DTO → доменные модели (`Product`, `Category`) |
| `data/remote/RemoteCatalogRepositories.kt` | `RemoteProductRepository` и `RemoteCategoryRepository` с кешем в памяти |

Зависимости Retrofit уже добавлены в `gradle/libs.versions.toml` и `app/build.gradle.kts`
(Retrofit `3.0.0`, `converter-kotlinx-serialization` `3.0.0`, OkHttp logging-interceptor `4.12.0` — версия совпадает с той, от которой зависит Retrofit 3.0.0).

---

## 2. Три шага для включения

### Шаг 1. Адрес сервера

Добавьте в `AppConfig.kt`:

```kotlin
// Базовый URL REST-сервера. Должен заканчиваться слэшем.
const val API_BASE_URL = "https://api.online06.ru/"
// true — включить лог HTTP-запросов в Logcat (только для отладки!)
const val API_DEBUG_LOGGING = true
```

### Шаг 2. Модуль Retrofit

Создайте `di/RemoteModule.kt`:

```kotlin
package ru.online06.shop.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import ru.online06.shop.AppConfig
import ru.online06.shop.data.remote.ShopApi
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

/** Провайдеры сети. Активируются вместе с биндингами в DataModule. */
@Module
@InstallIn(SingletonComponent::class)
object RemoteModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .apply {
            if (AppConfig.API_DEBUG_LOGGING) {
                addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BODY))
            }
        }
        .build()

    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient, json: Json): Retrofit = Retrofit.Builder()
        .baseUrl(AppConfig.API_BASE_URL)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    @Provides
    @Singleton
    fun provideShopApi(retrofit: Retrofit): ShopApi = retrofit.create(ShopApi::class.java)
}
```

### Шаг 3. Переключение биндингов

В `di/DataModule.kt` замените **две строки**:

```kotlin
// Было:
abstract fun bindProductRepository(impl: LocalProductRepository): ProductRepository
abstract fun bindCategoryRepository(impl: LocalCategoryRepository): CategoryRepository

// Стало:
@Binds @Singleton
abstract fun bindProductRepository(impl: RemoteProductRepository): ProductRepository

@Binds @Singleton
abstract fun bindCategoryRepository(impl: RemoteCategoryRepository): CategoryRepository
```

И замените импорты:

```kotlin
// было: import ru.online06.shop.data.assets.LocalProductRepository
// стало:
import ru.online06.shop.data.remote.RemoteProductRepository
import ru.online06.shop.data.remote.RemoteCategoryRepository
```

Соберите и запустите. Больше менять ничего не нужно: главная, каталог, поиск, карточка товара
и избранное читают данные через тот же интерфейс.

**Не трогайте** `CartRepository`, `FavoriteRepository`, `CustomerRepository`, `OrderRepository`,
`SearchRepository`, `SettingsRepository` — корзина, избранное, история заказов и данные клиента
должны работать офлайн и храниться на телефоне.

---

## 3. Требования к серверу

### GET /api/catalog

Ответ в том же формате, что и `assets/products.json` — значит ваш существующий файл
можно отдавать как есть, без переделки структуры:

```json
{
  "revision": 42,
  "categories": [
    { "slug": "tools", "title": "Строительный инструмент", "shortDescription": "…", "sortOrder": 1 }
  ],
  "products": [
    {
      "id": "t01",
      "name": "Шуруповёрт «МастерПро» 18 В",
      "category": "tools",
      "price": 7990,
      "oldPrice": 9490,
      "description": "…",
      "specs": { "Напряжение": "18 В" },
      "images": ["https://cdn.online06.ru/img/t01-1.jpg"],
      "stock": 12,
      "popular": true
    }
  ]
}
```

Заголовок ответа: `Content-Type: application/json; charset=utf-8` (иначе русские тексты поедут).
Объём до 1000 товаров — примерно 1–2 МБ, что нормально для одной загрузки при старте.

Опционально: если клиент отправляет `X-Revision: 42` и у вас нет обновлений,
отвечайте `304 Not Modified` — приложение оставит кеш и не потратит трафик.

### POST /api/orders

Принимает:

```json
{
  "number": "06-000007",
  "customerName": "Магомед Алиев",
  "customerPhone": "+79289300606",
  "customerAddress": "Магас, ул. Строителей, 12",
  "comment": "Позвонить заранее",
  "deliveryType": "COURIER",
  "paymentType": "CASH_ON_DELIVERY",
  "items": [ { "productId": "t01", "name": "Шуруповёрт", "price": 7990, "quantity": 2 } ]
}
```

Отвечает:

```json
{ "orderId": 7, "number": "06-000007", "status": "NEW" }
```

### Важные правила

1. **Только HTTPS.** Начиная с Android 9 обычный HTTP запрещён по умолчанию.
   Если очень нужен HTTP для теста — `android:usesCleartextTraffic="true"` в манифесте, но только в debug-сборке.
2. **Цены — целые числа в рублях.** Копейки не поддерживаются во всём приложении.
3. **Картинки** — полные URL `https://…`. После включения сервера поставьте
   `AppConfig.USE_NETWORK_IMAGES = true`, чтобы ссылки из ответа использовались вместо плейсхолдеров.
4. **CORS не нужен** — это не браузер.
5. **Лог запросов** (`API_DEBUG_LOGGING`) отключите перед публикацией: в BODY попадают телефон и адрес клиента.

---

## 4. Что сделать руками после включения сервера

| Задача | Где |
| --- | --- |
| Показывать реальный прогресс загрузки каталога вместо мгновенного `Loading` | `UiState.Loading` уже отрисовывается, дополнительно ничего не нужно |
| Отправлять заказ на сервер после сохранения в Room | вызовите `ShopApi.createOrder(...)` в `LocalOrderRepository.place()` после `orderDao.insertOrder(...)` |
| Обновлять статус заказа из сервера | `OrderRepository.updateStatus(...)` уже готов, добавьте периодический запрос `getOrder` |
| Кешировать каталог на диске, чтобы работал офлайн | сохраняйте ответ в Room (новая таблица `products`) или в файл кеша |
| Ограничить трафик | отдавайте `X-Revision` и используйте `304` |

---

## 5. Откат на локальные данные

Верните две строки в `di/DataModule.kt` — и приложение снова работает полностью офлайн
с каталогом из `assets/products.json`. Это удобно как аварийный режим:
можно держать обе реализации и переключать их одной строкой.

Если хотите переключаться без пересборки, вынесите выбор в `BuildConfig`:

```kotlin
// build.gradle.kts (app)
buildTypes {
    debug   { buildConfigField("boolean", "USE_REMOTE_DATA", "false") }
    release { buildConfigField("boolean", "USE_REMOTE_DATA", "true")  }
}

// DataModule.kt — вместо @Binds использовать @Provides
@Provides @Singleton
fun provideProductRepository(
    local: LocalProductRepository,
    remote: RemoteProductRepository
): ProductRepository = if (BuildConfig.USE_REMOTE_DATA) remote else local
```

---

## 6. Проверка после подключения

- [ ] Каталог загружается с сервера, счётчики категорий совпадают с реальными.
- [ ] `adb logcat` показывает запрос `GET …/api/catalog` и ответ 200.
- [ ] Включите режим полёта: последний загруженный каталог остаётся доступным (кеш в памяти).
- [ ] При выключенном сервере экран показывает «Не удалось загрузить данные» и кнопку «Повторить».
- [ ] После `refresh()` каталог читается заново.
- [ ] Корзина, избранное, история заказов и данные клиента по-прежнему работают без сети.
- [ ] Закрытие и повторный запуск приложения не приводят к повторному запросу каталога в рамках сессии (кеш).

---

## 7. Частые ошибки при миграции

> **Про импорт конвертера.** С Retrofit 2.11/3.0 конвертер kotlinx-serialization официально входит
> в состав Retrofit. Пакет — `retrofit2.converter.kotlinx.serialization.asConverterFactory`.
> Старый импорт `com.jakewharton.retrofit2.converter.kotlinx.serialization.…` больше не нужен:
> библиотека Jake Wharton архивирована в 2024 году.

| Ошибка | Причина |
| --- | --- |
| «Failed to connect to …» | сервер недоступен с телефона, `API_BASE_URL` с опечаткой или нет HTTPS-сертификата |
| Русские тексты «кракозябрами» | сервер отдаёт JSON без `charset=utf-8` |
| `Expected BEGIN_OBJECT but was BEGIN_ARRAY` | сервер возвращает массив товаров, а приложение ждёт объект с полем `products` |
| Каталог пуст, ошибок нет | `products` присутствует, но поле называется иначе — DTO игнорирует неизвестные поля |
| Крашит при старте после смены биндинга | забыли модуль `RemoteModule` — Hilt не нашёл `ShopApi` |
| Дублируется `Json` | передавайте один и тот же `Json` из `DbModule` в конвертер Retrofit |
