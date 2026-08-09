# API модуля

Публичный API описывает только обмен приложения с бизнес-логикой. Планирование сообщений, загрузка конфига, отсчет таймаутов и внутренние состояния принадлежат модулю `impl`.

```kotlin
interface BusinessLogic {
    val messagesToUser: Flow<String>

    fun start()

    fun loadConfig(configPath: String)

    fun sendByClient(message: String)
}
```

## Методы и поток

- `start()` запускает модуль. Он не принимает параметры и переводит модуль в ожидание конфига.
- `loadConfig(configPath)` загружает один конфиг. Сейчас `configPath` — путь к JSON-файлу в Android `assets`; источник файла можно заменить, не меняя API.
- `messagesToUser` выдает тексты сообщений, которые UI должен добавить в чат.
- `sendByClient(message)` передает модулю текст, отправленный пользователем.

## Подключение чата

```kotlin
businessLogic.messagesToUser.collect { message ->
    chat.showMessage(message)
}

businessLogic.start()
businessLogic.loadConfig("configs/active-config.json")

chat.onUserSend { message ->
    businessLogic.sendByClient(message)
}
```

UI не вычисляет окна отправки и таймауты. Модуль сам проверяет время, пропускает просроченные сообщения и отсчитывает таймауты. UI только показывает сообщения из `Flow` и передает действия пользователя в модуль.

## Что не входит в API

Не публикуются модели конфигурации, время, таймеры, состояния, сохранение ответов, логирование и внутренние идентификаторы вопросов.
