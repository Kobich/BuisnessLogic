package com.engboost.buisnesslogic

import android.content.res.Resources
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import com.engboost.buisnesslogic.chat.BusinessChatViewModel
import com.engboost.buisnesslogic.impl.BusinessLogicFactory
import com.engboost.buisnesslogic.ui.session.SessionChatUi

private const val ACTIVE_CONFIG_PATH = "configs/active-config.json"

class MainActivity : AppCompatActivity() {
    private var sessionTheme: Resources.Theme? = null

    private val chatViewModel by lazy {
        BusinessChatViewModel.Factory(
            businessLogic = BusinessLogicFactory.create(applicationContext),
            configPath = ACTIVE_CONFIG_PATH,
        ).let { factory ->
            ViewModelProvider(this, factory)[BusinessChatViewModel::class.java]
        }
    }

    override fun getTheme(): Resources.Theme {
        return sessionTheme ?: super.getTheme().also { theme ->
            theme.applyStyle(com.engboost.buisnesslogic.ui.R.style.Classic_Dark, true)
            sessionTheme = theme
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.isNavigationBarContrastEnforced = false
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        setContent {
            val uiState by chatViewModel.uiState.collectAsState()
            SessionChatUi(
                state = uiState,
                onConversationSelected = chatViewModel::onConversationOpened,
                onSendMessage = chatViewModel::onMessageSubmitted,
            )
        }
    }
}
