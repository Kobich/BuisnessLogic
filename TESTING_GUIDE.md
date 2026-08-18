# Гайд по тестам BusinessLogic

Тесты бизнес-логики — обычные JVM unit-тесты. Эмулятор и запущенное приложение не нужны: время, тикер, хранилище ответов и логгер подменяются тестовыми двойниками.

## Быстрый запуск

Из корня проекта:

```powershell
.\gradlew.bat :business-logic:impl:testDebugUnitTest
```

Запустить один класс:

```powershell
.\gradlew.bat :business-logic:impl:testDebugUnitTest --tests "com.engboost.buisnesslogic.impl.BusinessLogicAnswerTest"
```

Отчёт Gradle после запуска:

```text
business-logic/impl/build/reports/tests/testDebugUnitTest/index.html
```

## Что уже покрыто

| Класс | Проверяет |
| --- | --- |
| `BusinessLogicSendWindowTest` | ожидание открытия окна отправки и пропуск просроченного сообщения |
| `BusinessLogicAnswerTest` | сохранение ответа, переход к следующему сообщению и ответ ровно в дедлайн |
| `BusinessLogicConfigLifecycleTest` | игнорирование нового конфига во время активного и повторный запуск завершённого |
| `BusinessLogicErrorHandlingTest` | продолжение сценария, если сохранение ответа упало |

Пошаговое текстовое описание сценариев находится в `business-logic/impl/TEST_SCENARIOS.md`.

## Как тесты управляют сценарием

Общие двойники лежат в `business-logic/impl/src/test/java/com/engboost/buisnesslogic/impl/BusinessLogicTestDoubles.kt`.

- `MutableCurrentTimeProvider` — задаёт время вручную: `timeProvider.currentTime = ...`.
- `ManualTicker` — выполняет одну периодическую проверку только по `ticker.tick()`.
- `RecordingAnswerStorage` — хранит сохранённые ответы в памяти; `saveError` имитирует ошибку записи.
- `RecordingLogger` — собирает технические события, которые можно проверять через `logger.events`.
- `receivedMessages(...)` — читает нужное число текстов из `messagesToUser`.

Поэтому в тестах не нужны `Thread.sleep()`, настоящий `ExecutorTicker`, Android `Context` или файл JSON.

## Шаблон нового сценария

1. Зафиксируйте начальное время через `Instant.parse(...)`.
2. Создайте `MutableCurrentTimeProvider`, при необходимости `ManualTicker`, storage и logger.
3. Соберите модуль через `createBusinessLogic(...)` и передайте конфиг лямбдой.
4. Вызовите `start()`, затем `loadConfig("config.json")`.
5. Сдвиньте время или вызовите `sendByClient(...)`.
6. Проверьте опубликованные сообщения, сохранённые ответы и нужные события logger.

Минимальная заготовка:

```kotlin
@Test
fun `publishes message when its window opens`() {
    val startedAt = Instant.parse("2026-08-10T05:00:00Z")
    val timeProvider = MutableCurrentTimeProvider(startedAt)
    val ticker = ManualTicker()

    val businessLogic = createBusinessLogic(
        configLoader = {
            config(
                messages = listOf(
                    outgoingMessage(
                        questionId = "question-1",
                        sendFrom = startedAt.plusSeconds(10),
                        sendUntil = startedAt.plusSeconds(20),
                        text = "Question",
                    ),
                ),
            )
        },
        timeProvider = timeProvider,
        ticker = ticker,
    )

    businessLogic.start()
    businessLogic.loadConfig("config.json")

    timeProvider.currentTime = startedAt.plusSeconds(10)
    ticker.tick()

    assertEquals(listOf("Question"), receivedMessages(businessLogic, count = 1))
}
```

## Что проверять в первую очередь

Для каждого изменения зафиксируйте внешний результат, а не детали реализации:

- текст появился или не появился в `messagesToUser`;
- ответ сохранён или не сохранён;
- следующий вопрос отправлен или конфиг завершён;
- при ошибке записано ожидаемое событие и сценарий не завис.

Если меняется правило времени, обязательно добавляйте границы: момент `sendFrom`, момент `sendUntil` и момент `answerDeadline`. По текущему контракту `sendUntil` и дедлайн ответа не включаются: в точке границы действие уже считается поздним.

