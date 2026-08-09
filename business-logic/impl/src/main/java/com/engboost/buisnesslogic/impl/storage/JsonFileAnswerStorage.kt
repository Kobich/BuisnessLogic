package com.engboost.buisnesslogic.impl.storage

import android.content.Context
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

internal class JsonFileAnswerStorage(
    context: Context,
) : AnswerStorage {
    private val answersDirectory = File(context.filesDir, "business-logic-answers")
    private val answers = mutableListOf<AnswerRecord>()
    private var currentConfigId: String? = null

    override fun startConfig(configId: String) {
        currentConfigId = configId
        answers.clear()
        writeAnswers()
    }

    override fun save(answer: AnswerRecord) {
        check(answer.configId == currentConfigId)
        answers += answer
        writeAnswers()
    }

    private fun writeAnswers() {
        check(answersDirectory.exists() || answersDirectory.mkdirs())
        answersFile().writer().use { writer ->
            writer.write(
                JSONObject()
                    .put("configId", currentConfigId)
                    .put("answers", JSONArray().apply {
                        answers.forEach { answer ->
                            put(
                                JSONObject()
                                    .put("questionId", answer.questionId)
                                    .put("answerText", answer.answerText)
                                    .put("answeredAt", answer.answeredAt.toString()),
                            )
                        }
                    })
                    .toString(2),
            )
        }
    }

    private fun answersFile(): File {
        val configId = checkNotNull(currentConfigId)
        require('/' !in configId && '\\' !in configId) { "configId must not contain path separators" }
        return File(answersDirectory, "$configId.json")
    }
}
