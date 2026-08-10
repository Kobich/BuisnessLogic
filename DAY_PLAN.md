# План на день: подключение чата

## Цель дня

В приложении работает один сценарий чата:

```text
config JSON -> BusinessLogic -> messagesToUser -> экран чата
поле ввода -> sendByClient -> BusinessLogic
```

Пользователь видит сообщение из конфигурации, отвечает на него, а бизнес-логика
принимает ответ и может отправить следующее сообщение.

## Шаги

1. Подключить модуль `:ui` в `app`:

   ```kotlin
   implementation(project(":ui"))
   ```

2. Создать в `ui` новый независимый пакет `chat`:

   ```text
   chat/
   ├── ChatScreen.kt
   ├── ChatMessage.kt
   ├── ChatMessageList.kt
   └── ChatInput.kt
   ```

3. Перенести в новый пакет только внешний вид из старых `MessageBubble.kt` и
   `ChatMessageList.kt`. Старые файлы `screens/home_screen` оставить без изменений
   как источник готовых визуальных решений.

4. Убрать из новых файлов зависимости ToolNeuron: Hilt, `HomeViewModel`, inference,
   RAG, web search, вложения, генерацию сообщений и drawer.

5. Создать простую UI-модель:

   ```kotlin
   data class ChatMessage(
       val id: String,
       val text: String,
       val isFromUser: Boolean,
   )
   ```

6. Создать `ChatViewModel` в `app`:
   - слушает `BusinessLogic.messagesToUser`;
   - добавляет входящие сообщения в список;
   - при отправке добавляет исходящее сообщение и вызывает `sendByClient(text)`.

7. В `MainActivity` создать `BusinessLogic`, вызвать `start()` и `loadConfig(...)`,
   затем отобразить `ChatScreen`.

## Не делать в этот день

- Историю чатов и боковую панель.
- Файлы, изображения и голосовой ввод.
- Markdown, поиск, RAG, inference и плагины.
- Hilt и массовую чистку всех перенесённых UI-файлов.

## Готово, когда

Сообщение из JSON-конфига появляется в чате, пользователь отправляет текст,
а бизнес-логика обрабатывает его и публикует следующее сообщение.
