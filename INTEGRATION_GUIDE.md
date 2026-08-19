# Интеграция модуля бизнес-логики

Эта статья описывает подключение готового модуля к Android-приложению. Состав публичного API, формат конфига и поведение сценария вынесены в [API_REFERENCE.md](API_REFERENCE.md).

## Что делает модуль

`BusinessLogic` получает сценарий из JSON-конфига, отправляет пользователю сообщения по расписанию, ждёт ответ на каждое сообщение и сохраняет принятые ответы во внутреннее хранилище приложения.

```text
JSON-конфиг → BusinessLogic → Flow<String> → экран чата
                              ↑                 │
                              └── sendByClient ──┘
```

Модуль не зависит от конкретного экрана, ViewModel, DI-фреймворка или навигации. UI отвечает только за показ входящего текста и передачу текста пользователя.

## Состав поставки

| Модуль | Назначение |
| --- | --- |
| `business-logic:api` | Публичный контракт `BusinessLogic`. |
| `business-logic:impl` | Готовая Android-реализация: чтение конфигов из `assets`, проверка времени, хранение ответов и Logcat-логи. Экспортирует `api`. |
| `ui` | Независимый модуль готового Compose-интерфейса чата. Его подключение описано в [UI_INTEGRATION_GUIDE.md](UI_INTEGRATION_GUIDE.md). |
| `app` | Демонстрационное приложение. В продукт переносить не нужно. |

Текущая поставка состоит из исходных Gradle-модулей, а не из опубликованного AAR.

## Требования

- `minSdk 31`;
- Java 11;
- репозитории `google()` и `mavenCentral()`;
- `kotlinx-coroutines-core` — поставляется транзитивно через модуль;
- любой `CoroutineScope` для сбора `messagesToUser`. В примере используется `lifecycleScope` из `androidx.lifecycle:lifecycle-runtime-ktx`.

## Подключение

### 1. Добавьте модули в проект

Скопируйте каталоги `business-logic/api` и `business-logic/impl` в целевой репозиторий. Зарегистрируйте их в `settings.gradle.kts`:

```kotlin
include(":business-logic:api")
include(":business-logic:impl")
```

В `build.gradle.kts` модуля приложения добавьте зависимость:

```kotlin
dependencies {
    implementation(project(":business-logic:impl"))
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:<version>")
}
```

Отдельная зависимость на `:business-logic:api` в приложении не нужна: `impl` уже предоставляет этот контракт.

### 2. Добавьте конфиг в `assets`

Готовая реализация читает JSON из `assets` приложения. Например:

```text
app/src/main/assets/configs/onboarding.json
```

Минимальный пример:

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

Путь передаётся относительно корня `assets`:

```kotlin
businessLogic.loadConfig("configs/onboarding.json")
```

Полное описание полей и правил валидации находится в [API_REFERENCE.md](API_REFERENCE.md#формат-конфига).

### 3. Создайте модуль и свяжите его с экраном

Создайте один экземпляр `BusinessLogic` на жизненный цикл экрана или приложения. **Сначала** подпишитесь на `messagesToUser`, **затем** запустите модуль и загрузите конфиг.

```kotlin
class ChatActivity : AppCompatActivity() {
    private lateinit var businessLogic: BusinessLogic

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        businessLogic = BusinessLogicFactory.create(applicationContext)

        lifecycleScope.launch {
            businessLogic.messagesToUser.collect { text ->
                showIncomingMessage(text)
            }
        }

        businessLogic.start()
        businessLogic.loadConfig("configs/onboarding.json")
    }

    private fun onUserMessageSent(text: String) {
        showOutgoingMessage(text)
        businessLogic.sendByClient(text)
    }
}
```

`showIncomingMessage` и `showOutgoingMessage` — код конкретного приложения. Модуль не подтверждает отрисовку и не управляет состоянием поля ввода.

## Проверка интеграции

1. Запустите приложение с конфигом, у которого текущее время попадает в окно `sendFrom` — `sendUntil`.
2. Убедитесь, что текст пришёл в `messagesToUser` и отображён на экране.
3. Передайте ответ через `sendByClient` до истечения `timeoutSeconds`.
4. Проверьте файл `<filesDir>/business-logic-answers/<configId>.json`.
5. При проблемах откройте Logcat по тегу `BusinessLogic`.

## Ограничения текущей реализации

- Одновременно выполняется только один конфиг на экземпляр `BusinessLogic`.
- Конфиг можно загрузить повторно только после завершения предыдущего.
- Готовая реализация читает конфиги только из `assets`.
- Нет публичных событий о завершении сценария, текущем состоянии или ошибке загрузки/сохранения.
- Активный сценарий не восстанавливается после перезапуска приложения.

Для собственной реализации хранилища, источника времени, логирования или загрузки конфигурации потребуется отдельная реализация интерфейса `BusinessLogic`.
