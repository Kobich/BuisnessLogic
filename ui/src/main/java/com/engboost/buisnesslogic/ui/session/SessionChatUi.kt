package com.engboost.buisnesslogic.ui.session

import android.view.LayoutInflater
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.ImageButton
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.engboost.buisnesslogic.ui.R
import com.engboost.buisnesslogic.ui.session.adapter.SessionConversationAdapter
import com.engboost.buisnesslogic.ui.session.adapter.SessionMessageAdapter
import com.engboost.buisnesslogic.ui.session.model.SessionConversation
import com.engboost.buisnesslogic.ui.session.model.SessionChatUiState
import com.engboost.buisnesslogic.ui.session.model.SessionMessage
import com.engboost.buisnesslogic.ui.session.v2.components.ConversationAppBar

@Composable
fun SessionChatUi(
    state: SessionChatUiState,
    onConversationSelected: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    modifier: Modifier = Modifier.fillMaxSize(),
) {
    var selectedConversationId by remember { mutableStateOf<String?>(null) }

    val selectedConversation = state.conversations.firstOrNull { it.id == selectedConversationId }
    BackHandler(enabled = selectedConversation != null) {
        selectedConversationId = null
    }
    if (selectedConversation == null) {
        SessionConversationList(
            conversations = state.conversations,
            onConversationSelected = {
                selectedConversationId = it
                onConversationSelected(it)
            },
            modifier = modifier,
        )
    } else {
        SessionConversationScreen(
            conversation = selectedConversation,
            messages = state.messages.filter { it.conversationId == selectedConversation.id },
            isReplyInputEnabled = state.isReplyInputEnabled,
            onBack = { selectedConversationId = null },
            onSendMessage = onSendMessage,
            modifier = modifier,
        )
    }
}

@Composable
private fun SessionConversationList(
    conversations: List<SessionConversation>,
    onConversationSelected: (String) -> Unit,
    modifier: Modifier,
) {
    AndroidView(
        modifier = modifier.systemBarsPadding(),
        factory = { context ->
            val root = LayoutInflater.from(context).inflate(R.layout.session_v2_home, null, false)
            val recyclerView = root.findViewById<RecyclerView>(R.id.sessionConversationList)
            val adapter = SessionConversationAdapter(onConversationSelected)
            recyclerView.layoutManager = LinearLayoutManager(context)
            recyclerView.adapter = adapter
            root.setTag(R.id.session_view_holder, SessionHomeHolder(adapter))
            root
        },
        update = { root ->
            val holder = root.getTag(R.id.session_view_holder) as SessionHomeHolder
            holder.adapter.submitList(conversations)
        },
    )
}

@Composable
private fun SessionConversationScreen(
    conversation: SessionConversation,
    messages: List<SessionMessage>,
    isReplyInputEnabled: Boolean,
    onBack: () -> Unit,
    onSendMessage: (String) -> Unit,
    modifier: Modifier,
) {
    val inputBarSurface = colorResource(R.color.classic_dark_1)

    Column(modifier = modifier) {
        ConversationAppBar(
            title = conversation.title,
            avatarLabel = conversation.title.firstOrNull()?.uppercase().orEmpty(),
            onBackPressed = onBack,
        )
        AndroidView(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(inputBarSurface)
                .navigationBarsPadding()
                .imePadding(),
            factory = { context ->
                val root = LayoutInflater.from(context)
                    .inflate(R.layout.session_v2_conversation_body, null, false)
                val recyclerView = root.findViewById<RecyclerView>(R.id.sessionMessageList)
                val input = root.findViewById<EditText>(R.id.inputBarEditText)
                val sendButton = root.findViewById<ImageButton>(R.id.sendButton)
                val microphoneButton = root.findViewById<ImageButton>(R.id.microphoneButton)
                val adapter = SessionMessageAdapter()
                val holder = SessionConversationHolder(
                    adapter = adapter,
                    sendButton = sendButton,
                    microphoneButton = microphoneButton,
                    input = input,
                )

                recyclerView.layoutManager = LinearLayoutManager(context)
                recyclerView.adapter = adapter

                fun sendText() {
                    val text = input.text.toString().trim()
                    if (text.isNotEmpty() && holder.isReplyInputEnabled) {
                        holder.onSendMessage(text)
                        input.text.clear()
                    }
                }

                sendButton.setOnClickListener { sendText() }
                input.setOnEditorActionListener { _, actionId, _ ->
                    if (actionId == EditorInfo.IME_ACTION_SEND) {
                        sendText()
                        true
                    } else {
                        false
                    }
                }
                input.doAfterTextChanged { holder.updateInputAction() }

                root.setTag(R.id.session_view_holder, holder)
                root
            },
            update = { root ->
                val holder = root.getTag(R.id.session_view_holder) as SessionConversationHolder
                holder.isReplyInputEnabled = isReplyInputEnabled
                holder.onSendMessage = onSendMessage
                holder.input.isEnabled = isReplyInputEnabled
                holder.updateInputAction()
                holder.adapter.submitList(messages)
                if (messages.isNotEmpty()) {
                    root.findViewById<RecyclerView>(R.id.sessionMessageList)
                        .scrollToPosition(messages.lastIndex)
                }
            },
        )
    }
}

private class SessionHomeHolder(
    val adapter: SessionConversationAdapter,
)

private class SessionConversationHolder(
    val adapter: SessionMessageAdapter,
    val sendButton: ImageButton,
    val microphoneButton: ImageButton,
    val input: EditText,
    var isReplyInputEnabled: Boolean = false,
    var onSendMessage: (String) -> Unit = {},
) {
    fun updateInputAction() {
        val showSendButton = isReplyInputEnabled && input.text?.isNotBlank() == true
        sendButton.visibility = if (showSendButton) View.VISIBLE else View.GONE
        sendButton.isEnabled = showSendButton
        microphoneButton.visibility = if (showSendButton) View.GONE else View.VISIBLE
    }
}
