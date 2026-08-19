# Demo UI: Session и ToolNeuron shell

Этот файл — единый справочник по демонстрационным интерфейсам репозитория. В нём описаны два независимых варианта UI:

1. **Session UI** — актуальная реализация в ветке `session-ui`.
2. **ToolNeuron shell** — предыдущая Compose-оболочка из ветки `tool-neuron-app-shell`.

Обе реализации являются демонстрацией того, как связать экран чата с модулем бизнес-логики. Они не входят в публичный API `business-logic` и не требуются для использования самого модуля.

## Как выбрать вариант

| Вариант | Где находится | Статус | Когда использовать |
| --- | --- | --- | --- |
| Session UI | текущая ветка `session-ui`, модуль `ui` | Актуальный demo UI | Нужен компактный чат в стиле Session, список диалогов и готовая связка с `BusinessLogic`. |
| ToolNeuron shell | ветка `tool-neuron-app-shell`, модуль `ui` | Альтернативная, не слитая с `session-ui` реализация | Нужна Compose-оболочка ToolNeuron с drawer, настройками темы и Markdown-элементами. |
| Legacy Session | `ui/src/legacy/session-android` в `session-ui` | Справочный исходный код, не собирается | Нужны детали исходного Session UI или материал для дальнейшего переноса. |

Одновременно использовать Session UI и ToolNeuron shell нельзя без отдельного объединения веток: оба варианта используют один Gradle-модуль `:ui`, но содержат разные наборы production-кода и разные `MainActivity`.

## Общая схема demo

```text
BusinessLogic
    │ messagesToUser: Flow<String>
    ▼
ViewModel или Compose state holder
    │ state + callbacks
    ▼
Demo UI
    │ текст пользователя
    └──────────────► BusinessLogic.sendByClient(text)
```

UI не рассчитывает временные интервалы, не запускает таймауты и не сохраняет ответы. Это обязанности `business-logic:impl`.

---

## Session UI — текущая реализация

### Откуда взят

Актуальный интерфейс был добавлен коммитом `52f4a79 Port Session chat UI shell`. В качестве визуального и структурного ориентира использовался Session Android.

В production-код перенесена небольшая самостоятельная оболочка: список диалогов, экран переписки, верхняя панель и строка ввода. Это не копия всего приложения Session и не подключение его исходников как зависимости.

### Где находится код

```text
ui/src/main/java/com/engboost/buisnesslogic/ui/session/
├── SessionChatUi.kt                  # публичная Compose-точка входа
├── adapter/                          # адаптеры RecyclerView
├── model/                            # UI-модели состояния
└── v2/components/ConversationAppBar.kt

ui/src/main/res/layout/
├── session_v2_home.xml               # список диалогов
└── session_v2_conversation_body.xml  # сообщения и поле ввода

app/src/main/java/com/engboost/buisnesslogic/
├── MainActivity.kt                   # подключение Compose-экрана
└── chat/BusinessChatViewModel.kt     # связка UI и BusinessLogic
```

### Как устроен интерфейс

`SessionChatUi` — единственный публичный composable модуля:

```kotlin
@Composable
fun SessionChatUi(
    state: SessionChatUiState,
    onConversationSelected: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    modifier: Modifier = Modifier.fillMaxSize(),
)
```

Он выбирает один из двух экранов:

1. **Список диалогов** — `SessionConversationAdapter` показывает `state.conversations`.
2. **Экран диалога** — `SessionMessageAdapter` показывает сообщения выбранного `conversationId`.

Внешняя оболочка написана на Compose, а списки и поле ввода оставлены как XML-разметка внутри `AndroidView`. Это позволяет использовать готовые Android-компоненты Session-стиля без переноса всего экрана на Compose.

### Модели и callbacks

```kotlin
data class SessionChatUiState(
    val conversations: List<SessionConversation>,
    val messages: List<SessionMessage>,
    val isReplyInputEnabled: Boolean,
)
```

| Элемент | Кто заполняет | Как используется UI |
| --- | --- | --- |
| `SessionConversation` | ViewModel / приложение | Отображается в списке. `id` связывает диалог с сообщениями; `unreadCount` рисует счётчик. |
| `SessionMessage` | ViewModel / приложение | Отображается в выбранном диалоге. `isOutgoing = true` — сообщение пользователя. |
| `isReplyInputEnabled` | ViewModel / приложение | Включает поле ввода. При `false` отправка недоступна. |
| `onConversationSelected(id)` | Реализует приложение | Вызывается после открытия диалога; demo сбрасывает `unreadCount`. |
| `onSendMessage(text)` | Реализует приложение | Вызывается по кнопке Send или действию IME для непустого текста. |

`SessionChatUi` не владеет состоянием сообщений. После callback приложение формирует новое `SessionChatUiState` и передаёт его обратно.

### Как вызывается в demo-приложении

`MainActivity` создаёт `BusinessChatViewModel`, собирает его `uiState` и передаёт callbacks:

```kotlin
setContent {
    val uiState by chatViewModel.uiState.collectAsState()

    SessionChatUi(
        state = uiState,
        onConversationSelected = chatViewModel::onConversationOpened,
        onSendMessage = chatViewModel::onMessageSubmitted,
    )
}
```

`BusinessChatViewModel` выполняет связку с бизнес-модулем:

1. Создаёт `BusinessLogic` через `BusinessLogicFactory`.
2. Собирает `messagesToUser`.
3. Каждое входящее значение добавляет как `SessionMessage(isOutgoing = false)` и включает ввод.
4. При отправке пользователя добавляет `SessionMessage(isOutgoing = true)`, выключает ввод и вызывает `sendByClient(text)`.

Так пользователь может ответить только после входящего сообщения сценария. Это решение demo-приложения, а не ограничение самого UI-компонента.

### Что работает и что является заглушкой

Работает:

- открытие диалога и возврат к списку системной кнопкой «Назад»;
- вывод входящих и исходящих сообщений;
- отправка текста кнопкой или IME;
- прокрутка к последнему сообщению;
- блокировка ввода через `isReplyInputEnabled`.

Пока не имеет функциональности:

- кнопка микрофона — только визуальный элемент;
- вложения, запись голоса, поиск, управление несколькими сценариями и хранение истории сообщений.

### Legacy Session: что это и зачем оставлен

Каталог `ui/src/legacy/session-android` содержит исходные файлы Session Android, сохранённые **только для ознакомления** при переносе UI. Он не подключён к Android source sets и не попадает в APK/AAR.

```text
ui/src/legacy/session-android/app/src/main/java/org/thoughtcrime/securesms/
```

Не следует импортировать классы из этого каталога в production-код: они зависят от инфраструктуры оригинального приложения Session и не являются API этого репозитория. При повторном использовании кода необходимо отдельно проверить лицензию исходного файла: в legacy-коде встречаются заголовки GPL.

---

## ToolNeuron shell — альтернативная ветка

### Откуда взят и статус

ToolNeuron shell был перенесён из UI проекта ToolNeuron в две стадии:

- `27d161c Port ToolNeuron chat UI` — перенос компонентов чата;
- `1dc0e66 Add ToolNeuron app shell` — добавление оболочки, drawer и настроек.

Он существует в ветке `tool-neuron-app-shell` и **не является частью текущей ветки `session-ui`**. Просмотреть этот вариант можно без переключения рабочей ветки:

```bash
git show tool-neuron-app-shell:ui/src/main/java/com/engboost/buisnesslogic/ui/toolneuron/screens/system_ui/AppScaffold.kt
```

Для запуска нужно переключить рабочую копию на ветку `tool-neuron-app-shell` либо перенести нужные файлы осознанно, разрешив конфликты с Session UI.

### Что входит

```text
ui/src/main/java/com/engboost/buisnesslogic/ui/toolneuron/
├── screens/system_ui/AppScaffold.kt   # корневая навигационная оболочка
├── screens/home_screen/               # чат, сообщения, поле ввода, drawer
├── screens/settings/                  # экран настроек и темизации
├── components/                        # кнопки и Markdown-компоненты
├── model/                             # Chat, ChatMessage и вспомогательные модели
├── theme/                             # палитры, типографика, размеры и shapes
└── util/                              # метрики окна и безопасный clipboard
```

`AppScaffold` получает список `Chat`, текущий чат, сообщения и callbacks. В зависимости от ширины экрана он использует постоянный drawer на широком экране или модальный drawer на узком. Внутри доступны три экрана: чат, настройки и настройки темы.

`HomeScreen` отображает сообщения через `ChatMessageList` и нижнюю панель `HomeScreenBottomBar`. Для текста ответов предусмотрены `MarkdownText`, `MathRenderer` и `SyntaxHighlight`.

### Как ToolNeuron shell связывается с бизнес-модулем

В `tool-neuron-app-shell` это сделано непосредственно в `MainActivity` через Compose state:

1. `BusinessLogicFactory.create(applicationContext)` создаёт модуль.
2. `LaunchedEffect` собирает `messagesToUser` и добавляет `ChatMessage` с ролью `assistant`.
3. Callback `onSend` добавляет сообщение с ролью `user`, вызывает `sendByClient(text)` и выключает отправку до следующего входящего сообщения.
4. `AppScaffold` отображает обновлённые списки чатов и сообщений.

Там же `ThemeController` хранит выбранные режим и палитру, а `ToolNeuronTheme` применяет их к оболочке. В текущей Session-реализации этих компонентов нет.

### Рабочие возможности и заглушки

Работают:

- выбор чата, список чатов и drawer;
- показ сообщений и отправка текста;
- переходы «чат → настройки → темизация»;
- выбор режима темы и цветовой палитры;
- адаптация drawer к ширине окна.

Отображаются, но в demo не подключены к бизнес-функциональности:

- создание, удаление, закрепление и экспорт чатов;
- Store, Guide, Dev notes, сервер, кредиты, image task и плагины;
- инструменты, микрофон, контекст, озвучивание, регенерация и действия с сообщениями.

## Зависимости модуля `ui`

Для обеих версий используются Android library plugin и Kotlin Compose plugin. В текущем `ui/build.gradle.kts` также подключены:

- Compose BOM, `ui`, `graphics`, `material3` и `activity-compose`;
- `androidx.recyclerview:recyclerview` — нужен Session UI;
- AppCompat и Material Components — нужны Session-ресурсам и view-элементам;
- `io.github.kyant0:capsule` — зависимость UI-модуля.

Минимальная поддерживаемая версия Android — `minSdk 31`, Java — 11.

## Практические правила

- Для текущей разработки используйте Session UI из `session-ui`.
- Не переносите legacy-код напрямую: выбирайте отдельный компонент и переносите его зависимости осознанно.
- Не смешивайте файлы ToolNeuron shell с Session UI частично: они рассчитаны на разные модели и корневые экраны.
- Для собственной UI-оболочки подключайте только `business-logic:impl`; модуль `ui` необязателен.
