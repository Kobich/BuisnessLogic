# Исследование Session UI

Дата: 2026-08-16

Источник:

`C:/Users/RED.DOT/Downloads/session-android-dev/session-android-dev`

Исходный проект не изменялся.

## Главный вывод

Основной экран чата Session **не является Compose-экраном**. Это нативный Android UI на XML, `ConstraintLayout`, `RecyclerView` и собственных `View`-классах.

Compose в чате используется частично:

- верхняя панель подключается через `ComposeView`;
- диалоги подключаются через `ComposeView`;
- mini-player подключается через `ComposeView`;
- основной список сообщений и поле ввода остаются обычными Android View.

Это принципиально отличается от прошлого ToolNeuron UI, где мы переносили Compose-файлы и превращали ViewModel-зависимости в callback’и.

## Запуск исходного чата

Основной экран открывается через:

`app/src/main/java/org/thoughtcrime/securesms/conversation/v2/ConversationActivityV2.kt`

Порядок запуска:

```text
ConversationActivityV2
    -> @AndroidEntryPoint / Hilt injection
    -> ConversationViewModel через assisted factory
    -> ActivityConversationV2Binding.inflate(...)
    -> setContentView(binding.root)
    -> setupWindowInsets()
    -> ComposeView для верхней панели и диалогов
    -> setUpToolBar()
    -> setUpInputBar()
    -> setUpRecyclerView()
    -> observers ViewModel
```

Activity получает адрес разговора из `Intent` extra или URI. Без адреса возвращает пользователя на `HomeActivity`.

Основной layout:

`app/src/main/res/layout/activity_conversation_v2.xml`

## Структура основного экрана

В `activity_conversation_v2.xml` находятся:

- `ComposeView conversationAppBar` — верхняя панель;
- `ConversationRecyclerView` — список сообщений;
- `TypingIndicatorViewContainer` — индикатор набора текста;
- `InputBar` — поле ввода и кнопки;
- `SearchBottomBar` — нижняя панель поиска;
- `RecyclerView conversation_mention_candidates` — подсказки упоминаний;
- контейнеры вложений, камеры, GIF и документов;
- `InputBarRecordingView` — состояние записи голосового сообщения;
- `conversation_header` — заголовок разговора;
- `ComposeView dialog_open_url` — Compose-диалоги;
- `ComposeView miniPlayer` — аудиоплеер;
- элементы загрузки, запроса одобрения и прокрутки вниз.

## Основные файлы UI

### Activity и корневой layout

- `conversation/v2/ConversationActivityV2.kt`
- `res/layout/activity_conversation_v2.xml`
- `res/layout/view_conversation_header.xml`
- `res/layout/view_conversation_message_request_bar.xml`

### Поле ввода

- `conversation/v2/input_bar/InputBar.kt`
- `conversation/v2/input_bar/InputBarButton.kt`
- `conversation/v2/input_bar/InputBarEditText.kt`
- `conversation/v2/input_bar/InputBarRecordingView.kt`
- `res/layout/view_input_bar.xml`
- `res/layout/view_input_bar_recording.xml`

`InputBar` помечен `@AndroidEntryPoint` и связан с `InputbarViewModel`, разрешениями микрофона, вложениями, упоминаниями и голосовой записью.

### Список и отображение сообщений

- `conversation/v2/ConversationRecyclerView.kt`
- `conversation/v2/ConversationAdapter.kt`
- `conversation/v2/ConversationLoader.kt`
- `conversation/v2/messages/VisibleMessageView.kt`
- `conversation/v2/messages/VisibleMessageContentView.kt`
- `conversation/v2/messages/ControlMessageView.kt`
- `conversation/v2/messages/DeletedMessageView.kt`
- `conversation/v2/messages/DocumentView.kt`
- `conversation/v2/messages/QuoteView.kt`
- `conversation/v2/messages/VoiceMessageView.kt`
- `conversation/v2/messages/LinkPreviewView.kt`
- `conversation/v2/messages/EmojiReactionsView.kt`
- `conversation/v2/messages/OpenGroupInvitationView.kt`
- `res/layout/view_visible_message.xml`
- `res/layout/view_control_message.xml`
- `res/layout/view_deleted_message.xml`
- `res/layout/view_document.xml`
- `res/layout/view_quote.xml`
- `res/layout/view_voice_message.xml`

`VisibleMessageView` и дочерние View используют большое количество моделей Session, базы данных, форматтеров, вложений и Hilt-инъекций.

### Compose-части

- `ui/components/ConversationAppBar.kt`
- `conversation/v2/ConversationV2Dialogs.kt`
- Compose-функции в `MessageDetailActivity.kt`
- `ui/components/AudioMiniPlayer.kt`

Эти файлы нельзя считать самостоятельным Compose UI: они используют темы, ресурсы и модели исходного приложения.

## Hilt-зависимости

В исходном чате Hilt используется не только в Activity:

- `ConversationActivityV2` имеет `@AndroidEntryPoint`;
- `ConversationViewModel` имеет `@HiltViewModel` и `@AssistedInject`;
- `InputBar` имеет `@AndroidEntryPoint`;
- `VisibleMessageView` имеет `@AndroidEntryPoint`;
- `VisibleMessageContentView` имеет `@AndroidEntryPoint`;
- отдельные message View также используют Hilt;
- исходные ViewModel получают адрес разговора через assisted factory.

Главные зависимости `ConversationViewModel` включают:

- `ConversationRepository`;
- `StorageProtocol`;
- `ThreadDatabase`, `MmsDatabase`, `SmsDatabase`, `ReactionDatabase`;
- `GroupManagerV2`;
- `CallManager`;
- `RecipientRepository`;
- `AttachmentDownloadHandler`;
- `OpenGroupManager`;
- `CommunityApiExecutor`;
- `AudioPlaybackManager`;
- `JobQueue`;
- множество Session-specific моделей и сервисов.

Поэтому копирование `ConversationActivityV2` или `ConversationViewModel` в наш проект не является переносом UI — это перенос значительной части приложения Session.

## Сравнение с прошлым ToolNeuron-переносом

### Что было с ToolNeuron

- исходный UI был Compose;
- мы копировали Compose-файлы в отдельную структуру;
- заменяли ViewModel на параметры и callback’и;
- оставляли пустыми действия, которые пока не нужны;
- переносили тему, иконки и визуальные компоненты;
- Hilt для UI не подключали.

### Что с Session

- основной UI нативный XML/View;
- часть custom View помечена `@AndroidEntryPoint`;
- сообщение строится через Adapter и View-классы;
- тема находится в ресурсах и атрибутах, а не только в Compose theme;
- для точного копирования нужен большой граф XML, drawable, dimens, styles, strings и custom View.

## Варианты реализации

### Вариант A — Compose Session UI без Hilt

Создать в нашем пустом `ui` собственный Compose-интерфейс, визуально повторяющий Session:

- верхняя панель;
- список чатов/сообщений;
- bubble пользователя и модуля;
- нативно выглядящее поле ввода;
- кнопки вложений, микрофона и отправки как заглушки;
- нижние панели и состояния клавиатуры.

Данные передавать через наш UI-контракт:

```kotlin
data class SessionChatUiState(
    val messages: List<SessionMessage>,
    val isSending: Boolean = false,
)
```

Callback’и:

```kotlin
onSendMessage: (String) -> Unit
onAttachmentClick: () -> Unit
onMicrophoneClick: () -> Unit
onBackClick: () -> Unit
```

Плюсы:

- соответствует архитектуре нашего проекта;
- не требует Hilt и Session database;
- легко подключается к BusinessLogic;
- сохраняет подход, который мы использовали с ToolNeuron.

Минус: это визуальная реконструкция, а не буквальный перенос XML.

### Вариант B — выбранный: нативный XML без Hilt

Скопировать только layout-структуру и сделать собственные простые View/Adapter:

- `activity_conversation_v2.xml` переработать под наш модуль;
- заменить `ConversationRecyclerView` на обычный `RecyclerView`;
- заменить `InputBar` на собственный `View` или XML-компонент;
- заменить `VisibleMessageView` на собственные message item layouts;
- удалить все `@AndroidEntryPoint` и Session-specific зависимости.

Плюсы:

- ближе к исходному способу построения Session UI;
- проще контролировать поведение клавиатуры и размеры XML.

Минус: нужно вручную переносить большую группу XML и custom View. Это не быстрый копипаст.

### Вариант C — копировать Session вместе с Hilt

Не рекомендуется. Потребует переносить:

- Hilt Application;
- database и repository слой;
- Session models;
- ресурсы и темы;
- сервисы сообщений;
- ViewModel и factories;
- большое количество сторонних зависимостей.

Это уже будет встраивание части приложения Session, а не UI-модуль.

## Выбранный подход

Выбран вариант B: нативный XML Session UI без Hilt.

В `ui/src/legacy/session-android` лежит ориентир из исходного проекта. В `ui/src/main` находится рабочая копия: она использует `RecyclerView`, XML-layout'ы, локальные модели и callback'и, но не подключает Session database, ViewModel, network или Hilt.

Интеграция с приложением остаётся Compose-compatible через `AndroidView`, а бизнес-логика передаёт готовое состояние списка и сообщений.

## Что добавила архитектурная документация Session

Документ `ARCHITECTURE.md` подтверждает, что экран разговора не является самостоятельным UI-модулем.

### Состояние приложения

Session использует несколько уровней состояния:

```text
Session config / network
    -> ConfigToDatabaseSync
    -> SQLCipher database
    -> Repository Flow
    -> ViewModel StateFlow
    -> Activity/View
```

Для UI важно только последнее звено: готовое состояние разговора. Переносить config, сеть, SQLCipher и синхронизацию в наш `ui` нельзя и не нужно.

### Жизненный цикл

Архитектура Session делит сервисы на:

- process-lifetime services — живут всё время жизни процесса;
- auth-aware/session-lifetime services — запускаются только при активной авторизации;
- foreground/background observers — меняют работу при переходе приложения в фон.

Это относится к polling, push, config sync, notification и job queue, а не к визуальному экрану. Наш модуль должен работать независимо от этих сервисов.

### Реактивная модель

В Session основной подход — `Flow -> combine/transform -> StateFlow -> UI`. Для нашего варианта это означает:

- BusinessLogic может быть источником сообщений;
- Activity или session ViewModel преобразует их в `SessionChatUiState`;
- UI только отображает state и вызывает callback’и;
- одноразовые действия лучше передавать callback’ами, а не связывать UI с Session-сервисами.

### Что нужно добавить в контракт переноса

Минимальный адаптер между нашей бизнес-логикой и Session UI:

```kotlin
interface SessionChatUiActions {
    fun sendMessage(text: String)
    fun selectChat(chatId: String)
    fun openDrawer()
    fun openSettings()
}
```

UI не должен знать про `LoginStateRepository`, `ConfigFactory`, `JobQueue`, `PollerManager`, `MessageParser`, `ReceivedMessageProcessor` или SQLCipher.

## Итог после чтения ARCHITECTURE.md

Документация не меняет рекомендацию, а усиливает её:

- Hilt в Session нужен для полного приложения и долгоживущих зависимостей;
- подключать Hilt только ради скопированного UI невыгодно;
- переносить нужно визуальную структуру и контракт состояния;
- для нашего проекта лучше сделать Compose Session UI без Hilt;
- native XML-вариант возможен, но только как самостоятельная реконструкция layout’ов и View, без Session ViewModel и сервисов.
