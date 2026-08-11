package com.engboost.buisnesslogic.impl

import com.engboost.buisnesslogic.impl.config.BusinessLogicConfigValidator
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class BusinessLogicConfigValidatorTest {
    private val now = Instant.parse("2026-08-10T05:00:00Z")

    @Test
    fun `rejects duplicate message ids`() {
        val invalidConfig = config(
            messages = listOf(
                outgoingMessage(
                    messageId = "duplicate",
                    sendFrom = now,
                    sendUntil = now.plusSeconds(10),
                ),
                outgoingMessage(
                    messageId = "duplicate",
                    sendFrom = now,
                    sendUntil = now.plusSeconds(10),
                ),
            ),
        )

        val error = assertFailsValidation {
            BusinessLogicConfigValidator.validate(invalidConfig)
        }

        assertEquals("message ids must be unique", error.message)
    }

    @Test
    fun `rejects invalid send window`() {
        val invalidConfig = config(
            messages = listOf(
                outgoingMessage(
                    messageId = "message",
                    sendFrom = now,
                    sendUntil = now,
                ),
            ),
        )

        val error = assertFailsValidation {
            BusinessLogicConfigValidator.validate(invalidConfig)
        }

        assertEquals("sendUntil must be later than sendFrom for message message", error.message)
    }

    private fun assertFailsValidation(action: () -> Unit): IllegalArgumentException {
        return try {
            action()
            throw AssertionError("Expected config validation to fail")
        } catch (error: IllegalArgumentException) {
            error
        }
    }
}
