# Онлайн 06 — возможные проблемы при запуске

Список отсортирован по вероятности: первые пункты встречаются чаще всего.
Если проблема не описана здесь, откройте `Build Output` в Android Studio и найдите
первую ошибку `e:` — она и есть причина, остальные обычно её следствие.

---

## 1. Gradle Sync не проходит

**«Could not resolve all files for configuration» / «Failed to transform …»**

- Проверьте интернет: первый Sync скачивает ~200 МБ зависимостей.
- Нужен **Gradle 8.13** — он указан в `gradle/wrapper/gradle-wrapper.properties`.
  Если Android Studio спрашивает «Use Gradle from: 'wrapper' or 'specified location'», выбирайте `wrapper`.
- Нужен **JDK 17**. `File → Settings → Build → Gradle → Gradle JDK` → `Embedded JDK 17` или `jbr-17`.
  JDK 21 тоже работает, JDK 11 — нет (AGP 8.x требует минимум 17).

**«Unsupported class file major version»** — вы запускаете сборку на JDK 8/11. Переключите Gradle JDK.

**В репозитории нет `gradle-wrapper.jar`.**
Файлы-бинарники не хранятся в проекте, поэтому после копирования папки выполните один раз:

```bash
gradle wrapper --gradle-version 8.13
```

Или просто откройте проект в Android Studio — она сама скачает дистрибутив по `distributionUrl`.

**«Version catalog has an invalid entry»** — ошибка синтаксиса в `gradle/libs.versions.toml`:
проверьте кавычки и что каждая ссылка `version.ref = "…"` указывает на существующий ключ в `[versions]`.

---

## 2. Ошибки KSP (Room, Hilt)

**«Cannot find implementation for …Database»** — не подключён процессор.
В `app/build.gradle.kts` должна быть строка `ksp(libs.androidx.room.compiler)`, и выше — плагин `alias(libs.plugins.ksp)`.

**«[Hilt] Cannot inject …»** — у класса нет `@Inject constructor(...)` или он объявлен в интерфейсе.
Все `@Binds`-провайдеры живут в `di/DataModule.kt`, все `@Provides` — в `di/DbModule.kt`.

**Версии KSP и Kotlin должны совпадать до тире.**
В проекте: Kotlin `2.2.20`, KSP `2.2.20-2.0.4`. Обновляя Kotlin (например, до `2.2.21`),
обязательно меняйте и KSP на `2.2.21-x.y.z`, иначе сборка упадёт с ошибкой несовместимости.

**«Schema export directory is not provided»** — в `app/build.gradle.kts` есть блок `ksp { arg("room.schemaLocation", …) }`.
Не удаляйте его: схема нужна для будущих миграций.

---

## 3. Ошибки Compose

**«@Composable invocations are not allowed inside the lambda»** — вызов `stringResource()` или другой
composable-функции внутри `onClick { … }`. Решение: поднять значение на уровень композабла.

```kotlin
// Так нельзя:
Button(onClick = { Text(stringResource(R.string.x)) })   // ← ошибка

// Так правильно:
val label = stringResource(R.string.x)
Button(onClick = { doSomething(label) }) { … }
```

**«Unresolved reference: extended»** — забыли `import ru.online06.shop.ui.theme.extended`.
Это extension-свойство `MaterialTheme`, обычный импорт обязателен.

**«Missing @Composable modifier»** — вызов composable-функции из обычной функции. Добавьте `@Composable` над функцией.

**Тема не меняется в превью** — `@Preview` должен обёртывать контент в `Online06Theme(darkTheme = true/false)`.
Превью без темы рисуется системными цветами Material 3 и выглядит «неправильно».

---

## 4. Картинки не показываются

По умолчанию включены локальные плейсхолдеры: `AppConfig.USE_NETWORK_IMAGES = false`.
Тогда поле `images` из `products.json` игнорируется и рисуются векторные картинки
`img_tools`, `img_bikes`, `img_pools`, `img_audio`, `img_home`, `img_other`.

**Пустые серые квадраты во всех карточках** — для какой-то категории нет ресурса.
Компонент `ProductImage` ищет имя по карте `LOCAL_DRAWABLES`, а при неудаче — через `getIdentifier`.
Добавьте файл `app/src/main/res/drawable/img_<slug>.xml` или добавьте пару в карту.

**Хочу показать реальные фото** — поставьте `USE_NETWORK_IMAGES = true` и укажите в `products.json`
полные URL `https://…`. Проверьте, что в `AndroidManifest.xml` остался `<uses-permission android:name="android.permission.INTERNET"/>`.

**Приложение работает без сети** — да, это задумано. Каталог встроен в APK (`assets/products.json`),
корзина и заказы хранятся локально. Сеть нужна только для реальных фотографий и, позже, сервера.

---

## 5. Мессенджеры не открываются

**WhatsApp/Telegram/Max не находятся, хотя установлены.**
В `AndroidManifest.xml` должен быть блок `<queries>` с пакетами:
`com.whatsapp`, `com.whatsapp.w4b`, `org.telegram.messenger`, `org.telegram.messenger.web`, `ru.oneme.app`.
Без него Android 11+ скрывает установленные приложения, и `getLaunchIntentForPackage` возвращает `null`.

**«Открыли ссылку в браузере» вместо приложения** — так и задумано: если клиента нет,
ссылка `wa.me` / `t.me` открывается в браузере и продолжает работу.

**Текст не появился в чате** — WhatsApp передаёт текст сам (он в ссылке), а Telegram и Max
копируют его в буфер обмена. Нажмите долгим тапом в поле сообщения → «Вставить».
Приложение показывает эту подсказку после открытия.

---

## 6. База данных

**После изменения сущностей Room падает при запуске** — в `di/DbModule.kt` стоит
`fallbackToDestructiveMigration(dropAllTables = true)`: база пересоздаётся, корзина и заказы стираются.
Это удобно в разработке, но **перед релизом обязательно** замените на настоящие `Migration`-объекты,
иначе обновление приложения у клиентов удалит историю заказов.

**«Table … has no column …»** — сущность изменилась, а версия базы осталась `1`.
В разработке достаточно поднять `version` в `@Database` и пересобрать.

**Схема не экспортируется** — файлы появятся в `app/schemas/` после первой успешной сборки.

---

## 7. Оформление заказа

**Кнопка «Подтвердить заказ» всегда неактивна** — есть ошибки валидации.
Посмотрите поля: имя ≥ 2 символов, телефон 11 цифр, адрес ≥ 5 символов (только для курьера),
сумма ≥ `AppConfig.MIN_ORDER_SUM`. Тексты ошибок показываются под полями.

**После заказа корзина пуста, а заказ не видно** — заказ лежит в **Профиль → История заказов**.
На экране «Заказ оформлен» состав показывается сразу; вернуться к нему можно из профиля.

**Телефон вводится с искажениями** — в состоянии хранятся только цифры
(`PhoneMask.digits`), маска рисуется отдельно. В заказ и в текст менеджеру уходит `+79289300606`.

---

## 8. Нижняя панель и навигация

**Панель пропала на карточке товара** — так и задумано: панель показывается только на пяти вкладках
(`TopLevelDestination.isTopLevel`). Кнопка «назад» находится в шапке экрана и в системной панели.

**Вкладка потеряла состояние прокрутки** — переходы между вкладками должны идти через
`navigateToTab()` (там `saveState/restoreState`). Прямой `navigate(route)` сбрасывает стек.

**Бейдж корзины не обновляется** — счётчик живёт в `AppViewModel.cartCount` и подписан на Room.
Если вы видите ноль при непустой корзине, проверьте, что корзина наполняется тем же `CartRepository`
(он единственный, `@Singleton`).

---

## 9. Сборка release

**Release-сборка падает на kotlinx-serialization** — в `app/proguard-rules.pro` уже есть keep-правила
для сериализаторов и моделей `ru.online06.shop.domain.model.**`. Если добавите новые пакеты с
`@Serializable`, допишите их туда же.

**APK не устанавливается «приложение не установлено»** — проверьте, что подписали сборку
(в `Build → Generate Signed App Bundle / APK`). Debug-сборка подписывается автоматически.

---

## 10. Веб-хаб (не относится к Android-приложению)

В репозитории рядом лежит Next.js-приложение для просмотра файлов проекта и статуса шагов.
Если оно не запускается — это не влияет на Android-проект: папка `android/` полностью самостоятельна.
