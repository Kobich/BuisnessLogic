# Подключение BusinessLogic

`BusinessLogic` отправляет пользователю сообщения из JSON-конфига, сам считает окна отправки и таймауты ответов, а затем сохраняет ответы в файл.

Сейчас модуль подключается исходниками Gradle-модулей, а не готовым AAR.

## 1. Добавить модули

Скопируйте в проект каталоги:

```text
business-logic/api
business-logic/impl
```

Зарегистрируйте их в `settings.gradle.kts`:

```kotlin
include(":business-logic:api")
include(":business-logic:impl")
```

В `build.gradle.kts` модуля приложения добавьте реализацию:

```kotlin
dependencies {
    implementation(project(":business-logic:impl"))
}
```

`impl` уже экспортирует публичный API. Отдельная зависимость на `:business-logic:api` в приложении не нужна.

Минимальные требования текущей реализации: `minSdk 31`, Java 11, Kotlin Coroutines, `google()` и `mavenCentral()`.

Пример ниже использует `lifecycleScope`; для него добавьте `androidx.lifecycle:lifecycle-runtime-ktx` или используйте собственный `CoroutineScope` приложения.

## 2. Положить конфиг в assets

Production-реализация читает JSON из `assets`. Например:

```text
app/src/main/assets/configs/onboarding.json
```

Путь передаётся относительно корня `assets`:

```kotlin
businessLogic.loadConfig("configs/onboarding.json")
```

Минимальный конфиг:

```json
{
  "configId": "onboarding",
  "checkIntervalSeconds": 1,
  "messages": [
    {
      "id": "welcome",
      "sendFrom": "2026-08-10T05:00:00Z",
      "sendUntil": "2030-01-01T00:00:00Z",
      "timeoutSeconds": 30,
      "text": "Как прошло знакомство с модулем?"
    }
  ]
}
```

- `sendFrom` и `sendUntil` — ISO-8601 с часовым смещением или `Z`.
- Сообщение отправляется только в интервале `sendFrom <= now < sendUntil`.
- Таймаут ответа начинается после публикации текста модулем.
- `configId` и каждый `id` должны быть непустыми; `id` уникален в пределах конфига.

## 3. Создать и запустить модуль

Создайте один экземпляр на жизненный цикл приложения или экрана. Сначала подпишитесь на сообщения, затем запустите модуль и загрузите конфиг:

```kotlin
private lateinit var businessLogic: BusinessLogic

override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    businessLogic = BusinessLogicFactory.create(applicationContext)

    lifecycleScope.launch {
        businessLogic.messagesToUser.collect { text ->
            showMessageInChat(text)
        }
    }

    businessLogic.start()
    businessLogic.loadConfig("configs/onboarding.json")
}
```

При отправке текста из чата передайте его в модуль:

```kotlin
businessLogic.sendByClient(userText)
```

UI не рассчитывает время, не запускает таймаут и не подтверждает отрисовку сообщения. Это делает `BusinessLogic`.

## 4. Поведение

- Повторный `start()` игнорируется.
- Одновременно активен только один конфиг. Новый `loadConfig()` при активном конфиге игнорируется и логируется.
- После ответа или таймаута модуль сам переходит к следующему подходящему сообщению.
- Ответ принимается только пока модуль ожидает ответ на текущее сообщение.
- После завершения конфига можно загрузить следующий.
- Технические события доступны в Logcat по тегу `BusinessLogic`.

## 5. Где лежат ответы

Ответы сохраняются во внутреннем хранилище приложения:

```text
files/business-logic-answers/<configId>.json
```

Повторный запуск завершённого конфига с тем же `configId` перезаписывает этот файл.

## Публичный контракт

```kotlin
interface BusinessLogic {
    val messagesToUser: Flow<String>

    fun start()
    fun loadConfig(configPath: String)
    fun sendByClient(message: String)
}
```

`ui` — отдельный демонстрационный модуль Session-подобного чата. Для подключения только бизнес-логики он не требуется.
