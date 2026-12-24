package com.engboost.buisnesslogic.ui.session

import android.content.ClipboardManager
import android.content.ClipData
import android.view.inputmethod.EditorInfo
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.engboost.buisnesslogic.ui.R
import com.engboost.buisnesslogic.ui.session.adapter.SessionConversationAdapter
import com.engboost.buisnesslogic.ui.session.adapter.SessionMessageAdapter
import com.engboost.buisnesslogic.ui.session.adapter.toMessageRows
import com.engboost.buisnesslogic.ui.session.model.*
import com.engboost.buisnesslogic.ui.session.v2.components.ConversationAppBar

data class SessionChatActions(
    val onCreateChat: ((String) -> String)? = null,
    val onRenameProfile: ((String) -> Unit)? = null,
    val onAttach: ((String) -> Unit)? = null,
    val onRecord: ((String) -> Unit)? = null,
    val onOpenAttachment: ((SessionAttachment) -> Unit)? = null,
    val onCloseChat: () -> Unit = {},
)

@Composable
fun SessionChatUi(
    state: SessionChatUiState,
    onConversationSelected: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    modifier: Modifier = Modifier.fillMaxSize(),
    actions: SessionChatActions = SessionChatActions(),
    isDarkTheme: Boolean = isSystemInDarkTheme(),
) {
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val chat = state.conversations.firstOrNull { it.id == selectedId }
    val drafts = rememberSaveableStateHolder()
    fun close() {
        selectedId = null
        actions.onCloseChat()
    }
    BackHandler(chat != null) { close() }
    SessionTheme(isDarkTheme) {
        val surface = modifier.background(MaterialTheme.colorScheme.background)
        if (chat == null) {
            Home(state, actions, surface.systemBarsPadding()) {
                selectedId = it
                onConversationSelected(it)
            }
        } else {
            drafts.SaveableStateProvider(chat.id) {
                Conversation(chat, state, actions, onSendMessage, surface, ::close)
            }
        }
    }
}

@Composable
private fun Home(
    state: SessionChatUiState,
    actions: SessionChatActions,
    modifier: Modifier,
    open: (String) -> Unit,
) {
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var dialog by rememberSaveable { mutableIntStateOf(0) }
    fun clearSearch() {
        searching = false
        query = ""
    }
    BackHandler(searching) { clearSearch() }
    val chats = remember(state.conversations, state.messages, query) {
        val term = query.trim()
        if (term.isEmpty()) state.conversations else {
            val matches = state.messages.filter { it.text.contains(term, ignoreCase = true) }
                .associateBy { it.conversationId }
            state.conversations.mapNotNull { chat ->
                if (chat.title.contains(term, ignoreCase = true)) chat
                else matches[chat.id]?.let { chat.copy(preview = it.text, timestamp = it.timestamp) }
            }
        }
    }
    val currentOpen by rememberUpdatedState(open)
    Column(modifier.imePadding()) {
        if (searching) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(stringResource(R.string.session_search)) },
                singleLine = true,
                trailingIcon = {
                    TextButton(onClick = ::clearSearch) { Text(stringResource(android.R.string.cancel)) }
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            )
            if (chats.isEmpty()) Text(stringResource(R.string.session_empty), Modifier.padding(16.dp),
                color = MaterialTheme.colorScheme.onSurface)
        }
        SessionAndroidView(
            modifier = Modifier.fillMaxWidth().weight(1f),
            factory = { context ->
                val root = LayoutInflater.from(context).inflate(R.layout.session_v2_home, null)
                val list = root.findViewById<RecyclerView>(R.id.sessionConversationList)
                list.layoutManager = LinearLayoutManager(context)
                list.adapter = SessionConversationAdapter { currentOpen(it) }
                root.findViewById<View>(R.id.searchViewContainer).setOnClickListener { searching = true }
                root.findViewById<View>(R.id.newConversationButton).setOnClickListener { dialog = R.string.session_new }
                root.findViewById<View>(R.id.sessionProfile).setOnClickListener { dialog = R.string.session_profile }
                root
            },
            update = { root ->
                root.findViewById<View>(R.id.session_toolbar).isVisible = !searching
                root.findViewById<View>(R.id.newConversationButton).isVisible = !searching && actions.onCreateChat != null
                root.findViewById<View>(R.id.sessionProfile).isVisible = actions.onRenameProfile != null
                root.findViewById<TextView>(R.id.profileInitial).text = state.profileName.take(1).uppercase()
                val list = root.findViewById<RecyclerView>(R.id.sessionConversationList)
                (list.adapter as SessionConversationAdapter).submitList(chats)
            },
        )
    }
    if (dialog != 0) {
        val creating = dialog == R.string.session_new
        var value by rememberSaveable { mutableStateOf(if (creating) "" else state.profileName) }
        AlertDialog(
            onDismissRequest = { dialog = 0 },
            title = { Text(stringResource(dialog)) },
            text = {
                OutlinedTextField(value, { value = it.take(80) }, singleLine = true,
                    label = { Text(stringResource(if (creating) R.string.session_name else R.string.session_profile)) })
            },
            confirmButton = {
                TextButton(enabled = value.isNotBlank(), onClick = {
                    dialog = 0
                    if (creating) actions.onCreateChat?.invoke(value.trim())?.let(open)
                    else actions.onRenameProfile?.invoke(value.trim())
                }) { Text(stringResource(android.R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { dialog = 0 }) { Text(stringResource(android.R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun Conversation(
    chat: SessionConversation,
    state: SessionChatUiState,
    actions: SessionChatActions,
    send: (String) -> Unit,
    modifier: Modifier,
    close: () -> Unit,
) {
    val context = LocalContext.current
    val rows = remember(state.messages, chat.id) {
        state.messages.filter { it.conversationId == chat.id }.toMessageRows()
    }
    var info by rememberSaveable { mutableStateOf(false) }
    var selected by remember { mutableStateOf<SessionMessage?>(null) }
    val currentActions by rememberUpdatedState(actions)
    val currentSend by rememberUpdatedState(send)
    val draft = rememberSaveable { mutableStateOf("") }
    Column(modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
        ConversationAppBar(chat.title, chat.title.take(1).uppercase(), close, { info = true })
        SessionAndroidView(
            modifier = Modifier.weight(1f).fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer)
                .navigationBarsPadding().imePadding(),
            factory = { host ->
                val root = LayoutInflater.from(host).inflate(R.layout.session_v2_conversation_body, null)
                val list = root.findViewById<RecyclerView>(R.id.sessionMessageList)
                list.layoutManager = LinearLayoutManager(host)
                list.followBottomOnResize()
                list.adapter = SessionMessageAdapter(
                    onClick = { message ->
                        val open = currentActions.onOpenAttachment
                        if (message.attachment != null && open != null) open(message.attachment)
                        else selected = message
                    },
                    onLongClick = { selected = it },
                )
                val bar = InputBar(root, draft)
                bar.onSend = { currentSend(it) }
                bar.attach.setOnClickListener { currentActions.onAttach?.invoke(chat.id) }
                bar.mic.setOnClickListener { currentActions.onRecord?.invoke(chat.id) }
                root.setTag(R.id.session_view_holder, bar)
                root
            },
            update = { root ->
                val bar = root.getTag(R.id.session_view_holder) as InputBar
                bar.bind(state.isReplyInputEnabled, actions)
                val list = root.findViewById<RecyclerView>(R.id.sessionMessageList)
                val adapter = list.adapter as SessionMessageAdapter
                val last = rows.lastOrNull()?.message
                val changed = last?.id != adapter.currentList.lastOrNull()?.message?.id
                val follow = changed && last != null && (last.isOutgoing || !list.canScrollVertically(1))
                adapter.submitList(rows) {
                    if (follow) list.scrollToPosition(rows.lastIndex)
                }
            },
        )
    }
    if (info) {
        AlertDialog(
            onDismissRequest = { info = false },
            title = { Text(chat.title) },
            text = { Text(stringResource(R.string.session_messages, rows.size)) },
            confirmButton = { TextButton(onClick = { info = false }) { Text(stringResource(android.R.string.ok)) } },
        )
    }
    selected?.let { message ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(message.timestamp) },
            text = { Text(message.text, maxLines = 8) },
            confirmButton = {
                TextButton(onClick = {
                    context.getSystemService(ClipboardManager::class.java)
                        .setPrimaryClip(ClipData.newPlainText(chat.title, message.text))
                    selected = null
                }) { Text(stringResource(R.string.session_copy)) }
            },
            dismissButton = {
                TextButton(onClick = { selected = null }) { Text(stringResource(android.R.string.cancel)) }
            },
        )
    }
}

private class InputBar(root: View, draft: MutableState<String>) {
    val attach: View = root.findViewById(R.id.attachmentsButton)
    val mic: View = root.findViewById(R.id.microphoneButton)
    private val button: View = root.findViewById(R.id.sendButton)
    private val input: EditText = root.findViewById(R.id.inputBarEditText)
    private var canRecord = false
    var onSend: (String) -> Unit = {}

    init {
        button.setOnClickListener { submit() }
        input.setOnEditorActionListener { _, action, _ ->
            if (action == EditorInfo.IME_ACTION_SEND) {
                submit()
                true
            } else false
        }
        input.setText(draft.value)
        input.setSelection(input.length())
        input.doAfterTextChanged {
            draft.value = it.toString()
            updateButtons()
        }
    }

    fun bind(enabled: Boolean, actions: SessionChatActions) {
        input.isEnabled = enabled
        input.setHint(if (enabled) R.string.session_message else R.string.session_disabled)
        (attach.parent as View).isVisible = enabled && actions.onAttach != null
        canRecord = enabled && actions.onRecord != null
        updateButtons()
    }

    private fun updateButtons() {
        button.isVisible = input.isEnabled && input.text.isNotBlank()
        mic.isVisible = canRecord && !button.isVisible
    }

    private fun submit() {
        val text = input.text.toString().trim()
        if (text.isEmpty() || !input.isEnabled) return
        onSend(text)
        input.text.clear()
    }
}

// Keep the last bubble above the keyboard unless the reader scrolled up.
private fun RecyclerView.followBottomOnResize() {
    var atEnd = true
    addOnScrollListener(object : RecyclerView.OnScrollListener() {
        override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
            if (dy != 0) atEnd = !canScrollVertically(1)
        }
    })
    addOnLayoutChangeListener { _, _, _, _, bottom, _, _, _, oldBottom ->
        val count = adapter?.itemCount ?: 0
        if (atEnd && bottom < oldBottom && count > 0) scrollToPosition(count - 1)
    }
}
