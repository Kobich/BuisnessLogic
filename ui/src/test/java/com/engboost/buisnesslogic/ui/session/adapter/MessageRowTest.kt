package com.engboost.buisnesslogic.ui.session.adapter

import com.engboost.buisnesslogic.ui.session.model.SessionMessage
import org.junit.Assert.*
import org.junit.Test

class MessageRowTest {
    private val first = SessionMessage("1", "chat", "one", "09:00", true)
    private val incoming = SessionMessage("2", "chat", "two", "09:00", false)
    private val next = first.copy(id = "3", timestamp = "09:01")

    @Test fun incomingDoesNotRemoveLastOutgoingStatus() {
        val rows = listOf(first, incoming).toMessageRows()
        assertEquals(listOf(true, false), rows.map { it.showSent })
        assertEquals(listOf(true, false), rows.map { it.showTime })
    }

    @Test fun nextOutgoingChangesOldRowForDiffUtil() {
        val old = listOf(first, incoming).toMessageRows()
        val rows = listOf(first, incoming, next).toMessageRows()
        assertNotEquals(old.first(), rows.first())
        assertEquals(listOf(false, false, true), rows.map { it.showSent })
        assertTrue(rows.last().showTime)
    }

    @Test fun noFalseConfirmation() {
        assertFalse(listOf(incoming).toMessageRows().single().showSent)
        assertFalse(listOf(first.copy(isSent = false)).toMessageRows().single().showSent)
        assertTrue(emptyList<SessionMessage>().toMessageRows().isEmpty())
    }
}
