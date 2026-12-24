package com.engboost.buisnesslogic

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import com.engboost.buisnesslogic.chat.BusinessChatViewModel
import com.engboost.buisnesslogic.impl.BusinessLogicFactory
import com.engboost.buisnesslogic.ui.session.SessionChatUi

private const val ACTIVE_CONFIG_PATH = "configs/active-config.json"

class MainActivity : AppCompatActivity() {
    private val chatViewModel by lazy {
        BusinessChatViewModel.Factory(
            businessLogic = BusinessLogicFactory.create(applicationContext),
            configPath = ACTIVE_CONFIG_PATH,
        ).let { factory ->
            ViewModelProvider(this, factory)[BusinessChatViewModel::class.java]
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.isNavigationBarContrastEnforced = false
        setContent {
            val isDarkTheme = isSystemInDarkTheme()
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !isDarkTheme
                    isAppearanceLightNavigationBars = !isDarkTheme
                }
            }
            val uiState by chatViewModel.uiState.collectAsState()
            SessionChatUi(
                state = uiState,
                onConversationSelected = { chatViewModel.open(it) },
                onSendMessage = chatViewModel::send,
                isDarkTheme = isDarkTheme,
                actions = rememberDemoActions(chatViewModel, lifecycle, isDarkTheme),
            )
        }
    }
}
