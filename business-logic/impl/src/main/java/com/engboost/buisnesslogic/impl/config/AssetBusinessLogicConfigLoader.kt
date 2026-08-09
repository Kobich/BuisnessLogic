package com.engboost.buisnesslogic.impl.config

import android.content.Context
import java.time.Duration
import java.time.OffsetDateTime
import org.json.JSONObject

internal class AssetBusinessLogicConfigLoader(
    private val context: Context,
) : BusinessLogicConfigLoader {
    override fun load(configPath: String): BusinessLogicConfig {
        val content = context.assets.open(configPath).bufferedReader().use { reader ->
            reader.readText()
        }
        val root = JSONObject(content)
        val messages = root.getJSONArray("messages")

        return BusinessLogicConfig(
            configId = root.getString("configId"),
            checkInterval = Duration.ofSeconds(root.getLong("checkIntervalSeconds")),
            messages = List(messages.length()) { index ->
                val message = messages.getJSONObject(index)
                ScheduledOutgoingMessage(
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
