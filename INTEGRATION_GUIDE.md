# Подключение BusinessLogic и UI

Документ описывает текущий рабочий способ подключения модулей к Android-приложению. Он соответствует состоянию проекта на 11 августа 2026 года.

## Что подключается

```text
:business-logic:api   публичный контракт BusinessLogic
:business-logic:impl  Android-реализация, конфиги, время, таймауты и ответы
:ui                   список чатов и экран чата на Jetpack Compose
```

Модуль пока не опубликован в Maven и не поставляется готовым AAR. Текущий способ интеграции — добавить исходники трёх модулей в один Gradle-проект с приложением.

## Требования проекта

- Android `compileSdk = 36`.
- Android `minSdk = 31` или выше.
- Java 11.
- Jetpack Compose для подключения готового UI.
- Репозитории `google()` и `mavenCentral()`.
- Kotlin Coroutines для `Flow` в публичном API.

Текущая проверенная матрица:

```text
AGP             9.2.1
Kotlin          2.2.10
Compose BOM     2024.09.00
Coroutines      1.10.2
Activity Compose 1.13.0
Lifecycle       2.9.3
Capsule         2.1.3
```

Точные версии находятся в `gradle/libs.versions.toml`. При переносе модулей нужно также перенести используемые alias-записи `android-library`, `kotlin-compose`, `kotlinx-coroutines-core`, `androidx-core-ktx`, `androidx-activity-compose`, `androidx-lifecycle-runtime-ktx`, Compose BOM/UI/Material3 и `capsule`. Альтернатива — заменить aliases в `build.gradle.kts` модулей на зависимости принимающего проекта.

## 1. Добавить модули

Перенести в корень принимающего проекта каталоги:

```text
business-logic/api
business-logic/impl
ui
```

Каталог `ui/src/main/res` с файлами шрифтов также является частью UI-модуля и должен переноситься вместе с исходниками.

Зарегистрировать их в `settings.gradle.kts`:

```kotlin
include(":business-logic:api")
include(":business-logic:impl")
include(":ui")
```

В приложении подключить реализацию и UI:

```kotlin
dependencies {
    implementation(project(":business-logic:impl"))
    implementation(project(":ui"))
}
```

Отдельно добавлять `:business-logic:api` в приложение не требуется: `impl` экспортирует его через `api(project(...))`.

Если готовый UI не нужен, достаточно подключить только `:business-logic:impl`.

Текущий package и namespace содержат историческое написание `buisnesslogic`. Его нужно оставить без изменений либо переименовать согласованно во всех трёх модулях и импортах приложения.

## 2. Добавить JSON-конфиг

Конфиги production-реализация читает из Android assets. Например:

```text
app/src/main/assets/configs/active-config.json
```

Путь передаётся относительно корня assets, без префикса `assets/`:

```kotlin
businessLogic.loadConfig("configs/active-config.json")
```

Формат конфига:

```json
{
  "configId": "initial-onboarding",
  "checkIntervalSeconds": 1,
  "messages": [
    {
      "id": "module-introduction",
      "sendFrom": "2026-08-11T09:30:00Z",
      "sendUntil": "2030-01-01T00:00:00Z",
      "timeoutSeconds": 30,
      "text": "Как прошло знакомство с модулем?"
    }
  ]
}
```

Ограничения:

- `configId` должен быть непустым и не содержать `/` или `\`.
- `checkIntervalSeconds` должен быть больше нуля.
- Массив `messages` не должен быть пустым.
- `id` сообщения должен быть непустым и уникальным внутри конфига.
- `sendUntil` должен быть позже `sendFrom`.
- `timeoutSeconds` должен быть больше нуля.
- Дата и время задаются в ISO-8601 с часовым смещением или `Z`.

## 3. Создать и запустить BusinessLogic

Для приложения должен использоваться один долгоживущий экземпляр `BusinessLogic`:

```kotlin
private val businessLogic: BusinessLogic by lazy {
    BusinessLogicFactory.create(applicationContext)
}
```

Подписаться на сообщения, затем запустить модуль и загрузить конфиг:

```kotlin
lifecycleScope.launch {
    businessLogic.messagesToUser.collect { message ->
        showMessageInChat(message)
    }
}

businessLogic.start()
businessLogic.loadConfig("configs/active-config.json")
```

Ответ пользователя передаётся обратно без расчёта времени в UI:

```kotlin
businessLogic.sendByClient(userText)
```

Публичный контракт:

```kotlin
interface BusinessLogic {
    val messagesToUser: Flow<String>

    fun start()
    fun loadConfig(configPath: String)
    fun sendByClient(message: String)
}
```

## 4. Поведение BusinessLogic

- `start()` переводит модуль в ожидание конфига. Повторный запуск игнорируется.
- `loadConfig()` до `start()` игнорируется.
- Одновременно выполняется только один конфиг.
- Новый `loadConfig()` во время активного конфига игнорируется и записывается в Logcat.
- Модуль сам проверяет окна отправки и пропускает просроченные сообщения.
- Таймаут ответа начинается после публикации сообщения в `messagesToUser`.
- UI не подтверждает отрисовку, доставку или прочтение сообщения.
- Ответ принимается только во время ожидания ответа на текущее сообщение.
- После ответа или таймаута модуль самостоятельно переходит к следующему подходящему сообщению.
- После завершения конфига можно вызвать `loadConfig()` снова.

Технические события доступны в Logcat по тегу `BusinessLogic`.

## 5. Подключить готовый UI

Корневой Compose-контент нужно обернуть в тему модуля:

```kotlin
setContent {
    ToolNeuronTheme {
        AppContent()
    }
}
```

Основные публичные компоненты текущей интеграции:

- `ChatDrawerContent` — список закреплённых и недавних чатов.
- `ChatScreen` — верхняя панель, список сообщений, Markdown и панель ввода.
- `Chat` — модель элемента списка чатов.
- `ChatMessage` — модель сообщения; используемые роли: `assistant` и `user`.

Минимальная связь с BusinessLogic:

```kotlin
val messages = remember { mutableStateListOf<ChatMessage>() }
val canSendAnswer = remember { mutableStateOf(false) }

LaunchedEffect(businessLogic) {
    businessLogic.messagesToUser.collect { text ->
        messages += ChatMessage(
            id = "module-${messages.size}",
            chatId = "active-config",
            role = "assistant",
            content = text,
            timestamp = System.currentTimeMillis(),
        )
        canSendAnswer.value = true
    }
}

ChatScreen(
    title = "Бизнес-логика",
    messages = messages,
    canSend = canSendAnswer.value,
    onBack = {},
    onSend = { text ->
        messages += ChatMessage(
            id = "user-${messages.size}",
            chatId = "active-config",
            role = "user",
            content = text,
            timestamp = System.currentTimeMillis(),
        )
        businessLogic.sendByClient(text)
        canSendAnswer.value = false
    },
)
```

Полный текущий пример списка чатов, открытия чата и обмена сообщениями находится в `app/src/main/java/com/engboost/buisnesslogic/MainActivity.kt`.

## 6. Состояние UI

Из ToolNeuron перенесены:

- список чатов;
- экран и баблы сообщений;
- адаптивные отступы и формы компонентов;
- тема и шрифты Figtree/Maple Mono;
- Markdown, таблицы, кодовые блоки, подсветка синтаксиса и математическая разметка;
- поле ввода, индикатор контекста и кнопки инструментов, микрофона, отправки и Store.

Сейчас рабочими являются открытие чата, возврат назад и отправка текста. Кнопки инструментов, микрофона, контекста и Store являются визуальными болванками с пустыми callbacks. Hilt, ViewModel, inference и сервисы исходного ToolNeuron не подключались.

## 7. Сохранение ответов

Ответы сохраняются во внутреннем каталоге приложения:

```text
files/business-logic-answers/<configId>.json
```

На устройстве это соответствует:

```text
/data/data/<applicationId>/files/business-logic-answers/<configId>.json
```

Файл можно посмотреть через Device Explorer в Android Studio. При повторном запуске завершённого конфига с тем же `configId` файл очищается и записывается заново.

Пример результата:

```json
{
  "configId": "initial-onboarding",
  "answers": [
    {
      "questionId": "module-introduction",
      "answerText": "Всё понятно",
      "answeredAt": "2026-08-11T10:00:00Z"
    }
  ]
}
```

## 8. Текущие ограничения интеграции

- Нет опубликованного AAR или Maven-артефакта.
- Нет публичного `stop()`/`close()` для остановки ticker.
- Нет восстановления активного конфига после завершения процесса.
- Список чатов и сообщения демо-приложения хранятся только в памяти.
- `messagesToUser` передаёт только текст без идентификатора конфига, сообщения и состояния ожидания ответа.
- UI самостоятельно выставляет `canSend`; BusinessLogic пока не публикует это состояние.
- Одновременно поддерживается один активный конфиг.
- Публичного API чтения или экспорта файлов ответов пока нет.

## 9. Проверка подключения

1. Убедиться, что Gradle видит три модуля.
2. Положить валидный JSON в `app/src/main/assets`.
3. Создать один экземпляр `BusinessLogic`.
4. Подписаться на `messagesToUser`.
5. Вызвать `start()`, затем `loadConfig()`.
6. Дождаться сообщения в чате.
7. Отправить ответ через `sendByClient()`.
8. Проверить следующее сообщение или переход по таймауту.
9. Проверить JSON с ответами через Device Explorer.
10. Проверить события с тегом `BusinessLogic` в Logcat.
