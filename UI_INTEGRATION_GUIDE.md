# Интеграция UI-модуля

> Документ написан в Markdown и предназначен для свободного редактирования в репозитории или wiki.

## Назначение

Модуль `ui` — готовая оболочка чата в стиле Session: список диалогов, экран сообщений, верхняя панель и поле ввода. Это только представление: он не хранит данные, не создаёт ViewModel, не ходит в сеть и не зависит от конкретного источника сообщений.

```text
ViewModel / state holder ── SessionChatUi ── пользователь
          ↑                       │              │
          └──── callbacks ────────┴──────────────┘
```

Приложение передаёт текущее состояние и самостоятельно обрабатывает действия пользователя.

## Что входит в модуль

| Компонент | Назначение |
| --- | --- |
| `SessionChatUi` | Единственная публичная Compose-точка входа. Показывает список диалогов или выбранный диалог. |
| `SessionChatUiState` | Полное неизменяемое состояние интерфейса. |
| `SessionConversation` | Данные строки списка диалогов. |
| `SessionMessage` | Данные одного сообщения. |
| `SessionConversationAdapter` | Внутренний адаптер `RecyclerView` для списка диалогов. |
| `SessionMessageAdapter` | Внутренний адаптер `RecyclerView` для сообщений. |

Экран написан на Compose, но списки внутри реализованы как `RecyclerView`, встроенные через `AndroidView`. Это деталь реализации: приложению достаточно работать с публичными моделями и `SessionChatUi`.

## Требования

- `minSdk 31`, Java 11.
- Android-проект с включённым Compose.
- Репозитории `google()` и `mavenCentral()`.
- Для вызова `setContent` — `androidx.activity:activity-compose`.

Сам модуль использует Compose, AppCompat, RecyclerView, Material Components и библиотеку `io.github.kyant0:capsule`. При подключении Gradle-модуля они разрешаются вместе с ним.

## Подключение к проекту

### 1. Добавьте модуль

Скопируйте каталог `ui` в репозиторий приложения и зарегистрируйте модуль в `settings.gradle.kts`:

```kotlin
include(":ui")
```

### 2. Включите Compose и добавьте зависимость

В `build.gradle.kts` модуля приложения:

```kotlin
plugins {
    alias(libs.plugins.kotlin.compose)
}

android {
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":ui"))
    implementation(platform("androidx.compose:compose-bom:<version>"))
    implementation("androidx.activity:activity-compose:<version>")
}
```

Если проект не использует version catalog, подключите Kotlin Compose plugin и нужные AndroidX-зависимости обычными координатами Gradle.

## Публичный API

```kotlin
@Composable
fun SessionChatUi(
    state: SessionChatUiState,
    onConversationSelected: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    modifier: Modifier = Modifier.fillMaxSize(),
)
```

| Параметр | Как использовать |
| --- | --- |
| `state` | Передайте актуальное состояние из `StateFlow`, `LiveData` или другого state holder. |
| `onConversationSelected` | Получает `id` диалога после его открытия. Обычно здесь сбрасывают счётчик непрочитанных. |
| `onSendMessage` | Получает непустой текст после отправки пользователем. Добавьте сообщение в состояние и передайте его в слой данных. |
| `modifier` | Позволяет задать размер и Compose-модификаторы контейнера. По умолчанию UI занимает весь экран. |

`SessionChatUi` не меняет переданные данные. После любого callback приложение должно сформировать новое значение `state` и передать его обратно в composable.

## Модели состояния

```kotlin
data class SessionChatUiState(
    val conversations: List<SessionConversation> = emptyList(),
    val messages: List<SessionMessage> = emptyList(),
    val isReplyInputEnabled: Boolean = false,
)

data class SessionConversation(
    val id: String,
    val title: String,
    val preview: String,
    val timestamp: String,
    val unreadCount: Int = 0,
)

data class SessionMessage(
    val id: String,
    val conversationId: String,
    val text: String,
    val timestamp: String,
    val isOutgoing: Boolean,
)
```

| Поле | Значение |
| --- | --- |
| `conversations` | Список, который отображается на стартовом экране. `id` должен быть стабилен и уникален. |
| `messages` | Все сообщения всех диалогов. UI сам отфильтрует их по `conversationId` выбранного чата. |
| `isReplyInputEnabled` | Включает поле ввода. При `false` текстовое поле отключено, а вместо кнопки отправки показан микрофон. |
| `unreadCount` | Счётчик непрочитанных в списке диалогов. Его значение полностью контролирует приложение. |
| `isOutgoing` | `true` — сообщение пользователя, `false` — входящее. |

`timestamp` — уже готовая строка для отображения. UI не форматирует `Instant` или другие значения времени.

## Минимальный пример

```kotlin
class ChatViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(
        SessionChatUiState(
            conversations = listOf(
                SessionConversation(
                    id = "support",
                    title = "Поддержка",
                    preview = "Нет сообщений",
                    timestamp = "",
                ),
            ),
        ),
    )
    val uiState = _uiState.asStateFlow()

    fun openConversation(id: String) {
        _uiState.update { state ->
            state.copy(
                conversations = state.conversations.map { conversation ->
                    if (conversation.id == id) conversation.copy(unreadCount = 0) else conversation
                },
            )
        }
    }

    fun sendMessage(text: String) {
        val message = text.trim()
        if (message.isEmpty()) return

        _uiState.update { state ->
            state.copy(
                messages = state.messages + SessionMessage(
                    id = "outgoing-${state.messages.size}",
                    conversationId = "support",
                    text = message,
                    timestamp = "10:15",
                    isOutgoing = true,
                ),
            )
        }
    }
}
```

```kotlin
setContent {
    val state by viewModel.uiState.collectAsState()

    SessionChatUi(
        state = state,
        onConversationSelected = viewModel::openConversation,
        onSendMessage = viewModel::sendMessage,
    )
}
```

## Поведение интерфейса

- При старте отображается список из `state.conversations`.
- Нажатие на диалог открывает его и вызывает `onConversationSelected(id)`.
- В открытом диалоге показываются только сообщения с подходящим `conversationId`.
- Системная кнопка «Назад» возвращает из диалога к списку.
- Кнопка отправки и IME-действие `Send` передают текст в `onSendMessage`.
- При изменении списка сообщений UI прокручивает экран к последнему сообщению.
- Кнопка микрофона визуальная: обработчик записи голоса в текущей версии отсутствует.

## Что остаётся на стороне приложения

- Хранение и обновление `SessionChatUiState`.
- Формирование уникальных `id` и строк времени.
- Загрузка и сохранение истории сообщений.
- Реакция на `onConversationSelected` и `onSendMessage`.
- Навигация за пределами списка и экрана диалога.
- Реализация микрофона, вложений и других дополнительных действий.

Для реального экрана рекомендуется держать `SessionChatUiState` во `ViewModel` и передавать в UI через `StateFlow`. Демонстрационная реализация находится в `app/src/main/java/com/engboost/buisnesslogic/chat/BusinessChatViewModel.kt`.
