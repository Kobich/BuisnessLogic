package com.engboost.buisnesslogic.ui.toolneuron.screens.system_ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.engboost.buisnesslogic.ui.toolneuron.icons.TnIcons
import com.engboost.buisnesslogic.ui.toolneuron.model.Chat
import com.engboost.buisnesslogic.ui.toolneuron.model.ChatMessage
import com.engboost.buisnesslogic.ui.toolneuron.screens.home_screen.ChatDrawerContent
import com.engboost.buisnesslogic.ui.toolneuron.screens.home_screen.HomeScreen
import com.engboost.buisnesslogic.ui.toolneuron.screens.settings.SettingsScreen
import com.engboost.buisnesslogic.ui.toolneuron.screens.settings.SettingsThemingScreen
import com.engboost.buisnesslogic.ui.toolneuron.screens.settings.SettingsTopBar
import com.engboost.buisnesslogic.ui.toolneuron.theme.ColorPalette
import com.engboost.buisnesslogic.ui.toolneuron.theme.ThemeMode
import com.engboost.buisnesslogic.ui.toolneuron.util.LocalIsExpandedLayout
import kotlinx.coroutines.launch

@Composable
fun AppScaffold(
    chats: List<Chat>,
    currentChatId: String,
    messages: List<ChatMessage>,
    canSend: Boolean,
    themeMode: ThemeMode,
    colorPalette: ColorPalette,
    onChatSelected: (String) -> Unit,
    onSend: (String) -> Unit,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onColorPaletteSelected: (ColorPalette) -> Unit,
) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val isExpanded = LocalIsExpandedLayout.current
    var currentScreen by remember { mutableStateOf(AppScreen.Chat) }

    BackHandler(enabled = currentScreen != AppScreen.Chat) {
        currentScreen = when (currentScreen) {
            AppScreen.Chat -> AppScreen.Chat
            AppScreen.Settings -> AppScreen.Chat
            AppScreen.Theming -> AppScreen.Settings
        }
    }

    val drawerContent: @Composable () -> Unit = {
        ChatDrawerContent(
            chats = chats,
            currentChatId = currentChatId,
            showNewChatAction = true,
            showApplicationLinks = true,
            chatActionsEnabled = false,
            onChatSelected = { chatId ->
                onChatSelected(chatId)
                currentScreen = AppScreen.Chat
                scope.launch { drawerState.close() }
            },
            onNewChat = {},
            onDeleteChat = {},
            onPinChat = { _, _ -> },
            onExportChat = { _, _ -> },
            onNavigateToStore = {},
            onNavigateToGuide = {},
            onNavigateToDevNotes = {},
            onNavigateToSettings = {
                currentScreen = AppScreen.Settings
                scope.launch { drawerState.close() }
            },
            onNavigateToServer = {},
            onNavigateToCredits = {},
            onNavigateToImageTask = {},
            onNavigateToPlugins = {},
        )
    }

    val content: @Composable () -> Unit = {
        when (currentScreen) {
            AppScreen.Chat -> HomeScreen(
                title = chats.first { it.id == currentChatId }.title,
                messages = messages.filter { it.chatId == currentChatId },
                canSend = canSend,
                navigationIcon = TnIcons.Menu,
                navigationContentDescription = "Menu",
                showNavigationIcon = !isExpanded,
                onNavigationClick = {
                    if (!isExpanded) scope.launch { drawerState.open() }
                },
                onSend = onSend,
            )

            AppScreen.Settings -> Scaffold(
                modifier = Modifier.fillMaxSize(),
                topBar = { SettingsTopBar(onBack = { currentScreen = AppScreen.Chat }) },
            ) { innerPadding ->
                SettingsScreen(
                    innerPadding = innerPadding,
                    onOpenTheming = { currentScreen = AppScreen.Theming },
                )
            }

            AppScreen.Theming -> Scaffold(
                modifier = Modifier.fillMaxSize(),
                topBar = {
                    SettingsTopBar(
                        onBack = { currentScreen = AppScreen.Settings },
                        title = "Theming",
                        subtitle = "Mode and color palette",
                    )
                },
            ) { innerPadding ->
                SettingsThemingScreen(
                    innerPadding = innerPadding,
                    mode = themeMode,
                    palette = colorPalette,
                    onModeSelected = onThemeModeSelected,
                    onPaletteSelected = onColorPaletteSelected,
                )
            }
        }
    }

    if (isExpanded && currentScreen == AppScreen.Chat) {
        PermanentNavigationDrawer(
            drawerContent = {
                PermanentDrawerSheet(modifier = Modifier.width(320.dp)) { drawerContent() }
            },
            modifier = Modifier.fillMaxSize(),
            content = content,
        )
    } else {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = currentScreen == AppScreen.Chat,
            drawerContent = { ModalDrawerSheet { drawerContent() } },
            content = content,
        )
    }
}

private enum class AppScreen {
    Chat,
    Settings,
    Theming,
}
