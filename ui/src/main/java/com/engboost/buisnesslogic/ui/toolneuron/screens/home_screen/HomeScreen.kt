package com.engboost.buisnesslogic.ui.toolneuron.screens.home_screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.Alignment
import com.engboost.buisnesslogic.ui.toolneuron.components.ActionButton
import com.engboost.buisnesslogic.ui.toolneuron.icons.TnIcons
import com.engboost.buisnesslogic.ui.toolneuron.model.ChatMessage
import com.engboost.buisnesslogic.ui.toolneuron.theme.LocalDimens
import com.engboost.buisnesslogic.ui.toolneuron.theme.LocalTnShapes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    title: String,
    messages: List<ChatMessage>,
    canSend: Boolean,
    onNavigationClick: () -> Unit,
    onSend: (String) -> Unit,
    navigationIcon: ImageVector = TnIcons.ArrowLeft,
    navigationContentDescription: String = "Назад",
    showNavigationIcon: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val dimens = LocalDimens.current
    val shapes = LocalTnShapes.current
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Surface(
                        shape = shapes.full,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                    ) {
                        Text(
                            text = title,
                            modifier = Modifier.padding(
                                horizontal = dimens.spacingMd,
                                vertical = dimens.spacingSm,
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                },
                navigationIcon = {
                    if (showNavigationIcon) {
                        ActionButton(
                            onClickListener = onNavigationClick,
                            icon = navigationIcon,
                            contentDescription = navigationContentDescription,
                            modifier = Modifier.padding(start = dimens.screenPadding),
                        )
                    }
                },
                actions = {
                    Surface(
                        shape = shapes.full,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                        contentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(end = dimens.screenPadding)
                            .height(dimens.actionIconSize),
                        onClick = {},
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                start = dimens.spacingSm,
                                end = dimens.spacingMd,
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(dimens.spacingXs),
                        ) {
                            androidx.compose.material3.Icon(
                                imageVector = TnIcons.Download,
                                contentDescription = null,
                                modifier = Modifier.size(dimens.iconMd),
                            )
                            Text(
                                text = "Store",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            HomeScreenBottomBar(
                enabled = canSend,
                onSend = onSend,
            )
        },
    ) { scaffoldPadding ->
        ChatMessageList(
            messages = messages,
            streaming = null,
            isGenerating = false,
            speakingMessageId = null,
            loadingSpeakId = null,
            canSpeak = false,
            messageActionsEnabled = false,
            onSpeakToggle = { _, _ -> },
            onRegenerate = {},
            onDelete = {},
            onEditMessage = { _, _ -> },
            onForkFromMessage = {},
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding),
            contentPadding = PaddingValues(
                horizontal = dimens.spacingLg,
                vertical = dimens.spacingMd,
            ),
        )
    }
}
