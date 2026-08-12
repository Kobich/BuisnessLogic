package com.engboost.buisnesslogic

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.engboost.buisnesslogic.api.BusinessLogic
import com.engboost.buisnesslogic.data.ThemeController
import com.engboost.buisnesslogic.impl.BusinessLogicFactory
import com.engboost.buisnesslogic.ui.toolneuron.model.Chat
import com.engboost.buisnesslogic.ui.toolneuron.model.ChatMessage
import com.engboost.buisnesslogic.ui.toolneuron.screens.system_ui.AppScaffold
import com.engboost.buisnesslogic.ui.toolneuron.theme.ThemeMode
import com.engboost.buisnesslogic.ui.toolneuron.theme.ToolNeuronTheme
import com.engboost.buisnesslogic.ui.toolneuron.util.ProvideWindowMetrics

private const val BUSINESS_CHAT_ID = "active-config"
private const val ACTIVE_CONFIG_PATH = "configs/active-config.json"

class MainActivity : ComponentActivity() {
    private val businessLogic: BusinessLogic by lazy {
        BusinessLogicFactory.create(applicationContext)
    }
    private val themeController: ThemeController by lazy {
        ThemeController(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val mode by themeController.mode.collectAsState()
            val palette by themeController.palette.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (mode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            ToolNeuronTheme(darkTheme = darkTheme, palette = palette) {
                ProvideWindowMetrics {
                    BusinessLogicContent(
                        businessLogic = businessLogic,
                        themeController = themeController,
                    )
                }
            }
        }
    }
}

@Composable
private fun BusinessLogicContent(
    businessLogic: BusinessLogic,
    themeController: ThemeController,
) {
    val createdAt = remember { System.currentTimeMillis() }
    val messages = remember { mutableStateListOf<ChatMessage>() }
    val chats = remember {
        mutableStateListOf(
            Chat(
                id = BUSINESS_CHAT_ID,
                title = "Бизнес-логика",
                modelId = "business-logic",
                modelName = "Активный конфиг",
                createdAt = createdAt,
                updatedAt = createdAt,
            ),
        )
    }
    val mode by themeController.mode.collectAsState()
    val palette by themeController.palette.collectAsState()
    var currentChatId by remember { mutableStateOf(BUSINESS_CHAT_ID) }
    var canSendAnswer by remember { mutableStateOf(false) }

    fun updateBusinessChat() {
        val chatIndex = chats.indexOfFirst { it.id == BUSINESS_CHAT_ID }
        if (chatIndex >= 0) {
            chats[chatIndex] = chats[chatIndex].copy(
                updatedAt = System.currentTimeMillis(),
                messageCount = messages.count { it.chatId == BUSINESS_CHAT_ID },
            )
        }
    }

    LaunchedEffect(businessLogic) {
        businessLogic.messagesToUser.collect { text ->
            messages += ChatMessage(
                id = "module-${messages.size}",
                chatId = BUSINESS_CHAT_ID,
                role = "assistant",
                content = text,
                timestamp = System.currentTimeMillis(),
            )
            updateBusinessChat()
            canSendAnswer = true
        }
    }
    LaunchedEffect(businessLogic) {
        businessLogic.start()
        businessLogic.loadConfig(ACTIVE_CONFIG_PATH)
    }

    AppScaffold(
        chats = chats,
        currentChatId = currentChatId,
        messages = messages,
        canSend = canSendAnswer,
        themeMode = mode,
        colorPalette = palette,
        onChatSelected = { currentChatId = it },
        onSend = { text ->
            messages += ChatMessage(
                id = "user-${messages.size}",
                chatId = currentChatId,
                role = "user",
                content = text,
                timestamp = System.currentTimeMillis(),
            )
            updateBusinessChat()
            businessLogic.sendByClient(text)
            canSendAnswer = false
        },
        onThemeModeSelected = themeController::setMode,
        onColorPaletteSelected = themeController::setPalette,
    )
}
