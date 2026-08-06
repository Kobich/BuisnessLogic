package com.engboost.buisnesslogic.impl

import android.content.Context
import com.engboost.buisnesslogic.api.BusinessLogic
import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import org.json.JSONObject

object DemoBusinessLogicFactory {
    fun create(context: Context): BusinessLogic {
        return BusinessLogicImpl(
            config = AssetScenarioConfigLoader.load(context.applicationContext),
            currentTime = Instant::now,
            ticker = ExecutorTicker(),
            saveAnswer = { answer -> println("Saved demo answer: $answer") },
            log = { event -> println("[BusinessLogic] $event") },
        )
    }
}

private object AssetScenarioConfigLoader {
    private const val fileName = "demo-config.json"

    fun load(context: Context): ScenarioConfig {
        val content = context.assets.open(fileName).bufferedReader().use { reader ->
            reader.readText()
        }
        return parse(content)
    }

    private fun parse(content: String): ScenarioConfig {
        val root = JSONObject(content)
        val messages = root.getJSONArray("messages")

        return ScenarioConfig(
            configId = root.getString("configId"),
            checkInterval = Duration.ofSeconds(root.getLong("checkIntervalSeconds")),
            messages = List(messages.length()) { index ->
                val message = messages.getJSONObject(index)
                ScheduledMessage(
                    questionId = message.getString("id"),
                    sendFrom = OffsetDateTime.parse(message.getString("sendFrom")).toInstant(),
                    sendUntil = OffsetDateTime.parse(message.getString("sendUntil")).toInstant(),
                    answerTimeout = Duration.ofSeconds(message.getLong("timeoutSeconds")),
                    text = message.getString("text"),
                )
            },
        )
    }
}

private class ExecutorTicker : Ticker {
    private val executor = Executors.newSingleThreadScheduledExecutor { runnable ->
        Thread(runnable, "business-logic-ticker").apply {
            isDaemon = true
        }
    }
    private var scheduledTask: ScheduledFuture<*>? = null

    override fun start(interval: Duration, action: () -> Unit) {
        scheduledTask?.cancel(false)
        val intervalMillis = interval.toMillis().coerceAtLeast(1)
        scheduledTask = executor.scheduleAtFixedRate(
            action,
            intervalMillis,
            intervalMillis,
            TimeUnit.MILLISECONDS,
        )
    }

    override fun stop() {
        scheduledTask?.cancel(false)
        executor.shutdownNow()
    }
}
