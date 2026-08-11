package com.engboost.buisnesslogic.impl.storage

import android.content.Context
import java.io.File
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import org.json.JSONArray
import org.json.JSONObject

internal class JsonFileAnswerStorage(
    private val answersDirectory: File,
) : AnswerStorage {
    constructor(context: Context) : this(
        answersDirectory = File(context.filesDir, ANSWERS_DIRECTORY_NAME),
    )

    private var currentConfigId: String? = null
    private var answers: List<AnswerRecord> = emptyList()

    override fun startConfig(configId: String) {
        validateConfigId(configId)
        writeAnswers(configId, emptyList())
        currentConfigId = configId
        answers = emptyList()
    }

    override fun save(answer: AnswerRecord) {
        check(answer.configId == currentConfigId) {
            "Answer belongs to ${answer.configId}, but active config is $currentConfigId"
        }

        val updatedAnswers = answers + answer
        writeAnswers(answer.configId, updatedAnswers)
        answers = updatedAnswers
    }

    private fun writeAnswers(configId: String, answers: List<AnswerRecord>) {
        check(answersDirectory.exists() || answersDirectory.mkdirs()) {
            "Cannot create answers directory: ${answersDirectory.absolutePath}"
        }

        val targetFile = answersFile(configId)
        val temporaryFile = File.createTempFile(TEMPORARY_FILE_PREFIX, ".tmp", answersDirectory)
        try {
            Files.newBufferedWriter(temporaryFile.toPath(), StandardCharsets.UTF_8).use { writer ->
                writer.write(answersJson(configId, answers).toString(JSON_INDENT_SPACES))
            }
            Files.move(
                temporaryFile.toPath(),
                targetFile.toPath(),
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING,
            )
        } finally {
            temporaryFile.delete()
        }
    }

    private fun answersJson(configId: String, answers: List<AnswerRecord>): JSONObject {
        return JSONObject()
            .put("configId", configId)
            .put("answers", JSONArray().apply {
                answers.forEach { answer ->
                    put(
                        JSONObject()
                            .put("messageId", answer.messageId)
                            .put("answerText", answer.answerText)
                            .put("answeredAt", answer.answeredAt.toString()),
                    )
                }
            })
    }

    private fun answersFile(configId: String): File {
        validateConfigId(configId)
        return File(answersDirectory, "$configId.json")
    }

    private fun validateConfigId(configId: String) {
        require(configId.isNotBlank()) { "configId must not be blank" }
        require('/' !in configId && '\\' !in configId) {
            "configId must not contain path separators"
        }
    }

    private companion object {
        const val ANSWERS_DIRECTORY_NAME = "business-logic-answers"
        const val JSON_INDENT_SPACES = 2
        const val TEMPORARY_FILE_PREFIX = "answer-"
    }
}
