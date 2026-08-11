# UI module

Модуль содержит адаптированный Compose UI чата из ToolNeuron без зависимостей на его Hilt, ViewModel, inference и сервисы.

Production-код находится в `src/main/java`. Полный исходный UI ToolNeuron сохранён в `src/legacy/java` как справочный материал и не подключён к Android source sets.

## Подключённые компоненты

- `ChatDrawerContent` — список чатов.
- `ChatScreen` — готовая оболочка чата.
- `ChatMessageList` и `MessageBubble` — сообщения пользователя и модуля.
- `MarkdownText`, `MathRenderer` и `SyntaxHighlight` — форматирование ответов.
- `ToolNeuronTheme`, Figtree, Maple Mono, `Dimens` и `TnShapes` — визуальная система.
- `ChatInput` — поле ввода и нижняя панель действий.

Рабочими callbacks сейчас являются открытие чата, возврат и отправка текста. Инструменты, микрофон, контекст и Store отображаются как заготовки и пока ничего не выполняют.

Готовая инструкция подключения находится в корневом `INTEGRATION_GUIDE.md`. Текущий пример использования находится в `app/src/main/java/com/engboost/buisnesslogic/MainActivity.kt`.
