package com.engboost.buisnesslogic.ui.chat

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun ChatScreen(
    messages: List<ChatMessage>,
    canSend: Boolean,
    onSend: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            ChatInput(
                enabled = canSend,
                onSend = onSend,
            )
        },
    ) { contentPadding ->
        ChatMessageList(
            messages = messages,
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
        )
    }
}
