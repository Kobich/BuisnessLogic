package com.engboost.buisnesslogic

import android.graphics.Color
import android.widget.EditText
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.matcher.ViewMatchers.withId
import com.engboost.buisnesslogic.ui.R as UiR
import com.engboost.buisnesslogic.ui.session.SessionChatUi
import com.engboost.buisnesslogic.ui.session.model.SessionChatUiState
import com.engboost.buisnesslogic.ui.session.model.SessionConversation
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SessionThemeTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun hostThemeChangesWithoutLosingChatOrDraft() {
        val dark = mutableStateOf(false)
        val state = SessionChatUiState(
            conversations = listOf(SessionConversation("id", "Chat", "", "")),
            isReplyInputEnabled = true,
        )
        compose.setContent {
            SessionChatUi(state, {}, {}, isDarkTheme = dark.value)
        }
        onView(withId(UiR.id.conversationViewDisplayName)).perform(click())
        val input = onView(withId(UiR.id.inputBarEditText))
        input.perform(replaceText("draft"))
        for (mode in listOf(false, true, false)) {
            compose.runOnIdle { dark.value = mode }
            compose.waitForIdle()
            input.check { view, error ->
                if (error != null) throw error
                val field = view as EditText
                assertEquals(if (mode) Color.WHITE else Color.BLACK, field.currentTextColor)
                assertEquals("draft", field.text.toString())
            }
        }
    }
}
