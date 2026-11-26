# Онлайн 06 — Android-приложение интернет-магазина

Kotlin + Jetpack Compose + Material 3 + Room + Hilt. Без Firebase и без сервера:
на этапе 1 все данные лежат локально (`assets/products.json`, Room, DataStore).

## Как открыть проект

1. Скопируйте содержимое папки `android/` в отдельный каталог, например `Online06Shop/`.
2. Android Studio (Narwhal или новее, JDK 17 идёт в комплекте): **File → Open** и выберите этот каталог.
3. Дождитесь Gradle Sync. Нужен Gradle 8.13+ (указан в `gradle/wrapper/gradle-wrapper.properties`).
   Если у вас стоит Gradle старше — Studio предложит скачать нужную версию автоматически.
4. Запуск: `Run ▶ app`.

> В репозитории нет бинарного `gradle-wrapper.jar` — Android Studio сама скачает дистрибутив
> по `distributionUrl`. Если хочется классический `./gradlew`, выполните `gradle wrapper --gradle-version 8.13`.

## Структура пакетов

```
ru.online06.shop
├── ShopApplication.kt          @HiltAndroidApp — точка входа DI
├── MainActivity.kt             единственная Activity (Navigation Compose внутри)
├── AppConfig.kt                ВСЕ настраиваемые значения: контакты, доставка, баннеры
├── di/                         модули Hilt (замена data-слоя делается только здесь)
│   ├── AppModule.kt            базы, DataStore, репозитории
│   └── DispatchersModule.kt
├── domain/
│   ├── model/                  Product, Category, CartItem, Order, Customer
│   └── repository/             ProductRepository, CategoryRepository, OrderRepository (интерфейсы)
├── data/
│   ├── local/                  Room: AppDatabase, DAO, сущности
│   ├── assets/                 LocalProductRepository + чтение products.json
│   ├── prefs/                  DataStore: данные клиента, выбранный мессенджер, история поиска
│   └── repository/             реализации интерфейсов из domain
├── ui/
│   ├── theme/                  Color.kt, Theme.kt, Type.kt, Shapes.kt
│   ├── navigation/             NavGraph, нижняя панель, маршруты
│   ├── components/             ProductCard, SearchField, BannerCarousel, PriceText…
│   ├── home/  catalog/  search/
│   ├── product/  favorites/
│   ├── cart/  checkout/  success/
│   └── profile/
└── util/                       формат цен, телефонная маска, отправка в мессенджеры
```

## Зависимости (полный список)

| Что | Библиотека | Версия |
| --- | --- | --- |
| Сборка | AGP | 8.13.0 |
| Язык | Kotlin | 2.2.20 |
| Обработка аннотаций | KSP | 2.2.20-2.0.4 |
| UI | Compose BOM | 2025.09.01 (material3, foundation, ui) |
| Иконки | material-icons-extended | 1.7.8 |
| Навигация | navigation-compose | 2.9.5 |
| Жизненный цикл | lifecycle-*-compose | 2.9.4 |
| База | Room | 2.8.4 (runtime, ktx, compiler) |
| DI | Hilt | 2.57.2 + hilt-navigation-compose 1.3.0 |
| Настройки | DataStore Preferences | 1.1.7 |
| Картинки | Coil | 2.7.0 |
| JSON | kotlinx-serialization-json | 1.9.0 |
| Корутины | kotlinx-coroutines-android | 1.10.2 |

Плагины: `com.android.application`, `org.jetbrains.kotlin.android`,
`org.jetbrains.kotlin.plugin.compose`, `org.jetbrains.kotlin.plugin.serialization`,
`com.google.devtools.ksp`, `com.google.dagger.hilt.android`.

## Почему Hilt, а не ручной DI

Выбрал Hilt: он уже включён в сборку и не усложняет код — провайдеры лежат в одном файле
`di/AppModule.kt`, а ViewModel-ы получают зависимости конструктором (`@HiltViewModel`).
Если захотите максимально «плоский» проект — Hilt можно выкинуть целиком:
удалить плагины `ksp`+`hilt`, аннотации и собрать один `AppContainer` в `ShopApplication`.

## Отправка заказа менеджеру

`util/MessengerSender.kt` — единственное место, которое знает про мессенджеры:

| Мессенджер | Как отправляется | Если не установлен |
| --- | --- | --- |
| WhatsApp | текст прямо в ссылке `https://wa.me/<номер>?text=…` | открывается браузер (WhatsApp Web) |
| Telegram | текст копируется в буфер, открывается `https://t.me/<username>` | открывается браузер |
| Max | текст копируется в буфер, открывается ссылка из `AppConfig.MANAGER_MAX_URL` | открывается браузер |

После Telegram и Max приложение показывает подсказку **«Текст заказа скопирован, вставьте его в чат»**.
Пакеты мессенджеров объявлены в `<queries>` внутри AndroidManifest — иначе Android 11+
не даст проверить, установлено ли приложение.

Тексты сообщений собираются из `strings.xml` в `ui/contact/MessageTemplates.kt`:
номер заказа, позиции с количеством и ценой, итог, имя, телефон, способ получения и оплаты.

## Документация

| Документ | Когда читать |
| --- | --- |
| `docs/TROUBLESHOOTING.md` | Gradle Sync не проходит, ошибки KSP/Compose, картинки не показываются, мессенджеры не открываются, база пересоздаётся |
| `docs/TESTING_CHECKLIST.md` | перед каждым релизом: 13 разделов по экранам с ожидаемыми результатами |
| `docs/BACKEND_MIGRATION.md` | когда появится сервер: 3 шага включения REST API и требования к нему |

## Дорожная карта

1. ✅ Сборка, зависимости, манифест, каркас приложения
2. ✅ Тема, AppConfig, domain-модели, products.json (30 товаров), репозитории, Room
3. ✅ Навигация, нижняя панель, общие компоненты
4. ✅ Главная, Каталог, Поиск
5. ✅ Карточка товара, Избранное
6. ✅ Корзина и оформление заказа
7. ✅ Мессенджеры, история заказов, Профиль
8. ✅ Проверка: troubleshooting, чек-лист тестирования, подключение сервера

## Юнит-тесты

```
app/src/test/java/ru/online06/shop/util/FormatTest.kt              цены «12 990 ₽» и маска телефона
app/src/test/java/ru/online06/shop/util/ImagePlaceholderTest.kt    маркеры локальных картинок
app/src/test/java/ru/online06/shop/ui/checkout/CheckoutValidationTest.kt  валидация формы и доставка
```

Запуск: `./gradlew testDebugUnitTest` (или через панель Gradle в Android Studio).
