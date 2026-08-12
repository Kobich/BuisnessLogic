package com.engboost.buisnesslogic.ui.toolneuron.screens.home_screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.engboost.buisnesslogic.ui.toolneuron.components.ActionButton
import com.engboost.buisnesslogic.ui.toolneuron.icons.TnIcons
import com.engboost.buisnesslogic.ui.toolneuron.model.ChatMessage
import com.engboost.buisnesslogic.ui.toolneuron.model.StreamingFragment
import com.engboost.buisnesslogic.ui.toolneuron.theme.LocalDimens
import com.engboost.buisnesslogic.ui.toolneuron.theme.LocalTnShapes
import com.engboost.buisnesslogic.ui.toolneuron.theme.Motion
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private const val ROLE_ASSISTANT = "assistant"
private const val STREAMING_ITEM_KEY = "__streaming__"

@Composable
fun ChatMessageList(
    messages: List<ChatMessage>,
    streaming: StreamingFragment?,
    isGenerating: Boolean,
    speakingMessageId: String?,
    loadingSpeakId: String?,
    canSpeak: Boolean,
    messageActionsEnabled: Boolean = true,
    onSpeakToggle: (messageId: String, text: String) -> Unit,
    onRegenerate: () -> Unit,
    onDelete: (String) -> Unit,
    onEditMessage: (messageId: String, newContent: String) -> Unit,
    onForkFromMessage: (String) -> Unit,
    retrievalLabel: String? = null,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val dimens = LocalDimens.current
    val tnShapes = LocalTnShapes.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val totalItems = messages.size +
            (if (streaming != null) 1 else 0)
    val lastAssistantId = messages.lastOrNull { it.role == ROLE_ASSISTANT }?.id

    val canScrollForward by remember(listState) {
        derivedStateOf { listState.canScrollForward }
    }

    var stickToBottom by remember { mutableStateOf(true) }

    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { scrolling ->
                if (!scrolling) stickToBottom = !listState.canScrollForward
            }
    }

    LaunchedEffect(messages.size, totalItems) {
        if (totalItems > 0) stickToBottom = true
    }

    val streamingSignature = streaming?.let { it.content.length + it.thinkingContent.length } ?: 0

    LaunchedEffect(streamingSignature, totalItems) {
        if (stickToBottom && totalItems > 0 && !listState.isScrollInProgress) {
            listState.scrollToItem(totalItems - 1, scrollOffset = Int.MAX_VALUE)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(dimens.spacingMd),
        ) {
            items(items = messages, key = { it.id }) { message ->
                MessageBubble(
                    message = message,
                    canRegenerate = messageActionsEnabled && !isGenerating && message.id == lastAssistantId,
                    canDelete = messageActionsEnabled && !isGenerating,
                    canEdit = messageActionsEnabled && !isGenerating,
                    canFork = messageActionsEnabled && !isGenerating,
                    onRegenerate = onRegenerate,
                    onDelete = onDelete,
                    onEdit = onEditMessage,
                    onFork = onForkFromMessage,
                    isSpeaking = speakingMessageId == message.id,
                    isSpeakLoading = loadingSpeakId == message.id && speakingMessageId != message.id,
                    canSpeak = canSpeak,
                    onSpeakToggle = { onSpeakToggle(message.id, message.content) },
                )
            }
            if (streaming != null) {
                item(key = STREAMING_ITEM_KEY) {
                    if (retrievalLabel != null && streaming.content.isBlank() && streaming.thinkingContent.isBlank()) {
                        StreamingAssistantBubble(
                            content = "",
                            thinkingContent = "",
                            retrievalLabel = retrievalLabel,
                        )
                    } else if (streaming.content.isBlank() && streaming.thinkingContent.isBlank()) {
                        TypingIndicator()
                    } else {
                        StreamingAssistantBubble(
                            content = streaming.content,
                            thinkingContent = streaming.thinkingContent,
                            retrievalLabel = retrievalLabel,
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = canScrollForward && totalItems > 1,
            enter = fadeIn(Motion.state()) + scaleIn(Motion.state(), initialScale = 0.8f),
            exit = fadeOut(Motion.state()) + scaleOut(Motion.state(), targetScale = 0.8f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = dimens.spacingSm),
        ) {
            ActionButton(
                onClickListener = {
                    scope.launch {
                        if (totalItems > 0) {
                            listState.animateScrollToItem(totalItems - 1, scrollOffset = Int.MAX_VALUE)
                        }
                        stickToBottom = true
                    }
                },
                icon = TnIcons.ChevronDown,
                contentDescription = "Jump to bottom",
                shape = tnShapes.actionIcon,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
}
