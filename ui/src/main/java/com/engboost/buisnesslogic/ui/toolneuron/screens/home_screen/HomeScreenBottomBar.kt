package com.engboost.buisnesslogic.ui.toolneuron.screens.home_screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.clickable
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.engboost.buisnesslogic.ui.toolneuron.components.ActionButton
import com.engboost.buisnesslogic.ui.toolneuron.components.TnTextField
import com.engboost.buisnesslogic.ui.toolneuron.icons.TnIcons
import com.engboost.buisnesslogic.ui.toolneuron.theme.LocalDimens
import com.engboost.buisnesslogic.ui.toolneuron.theme.LocalTnShapes

@Composable
fun HomeScreenBottomBar(
    enabled: Boolean,
    onSend: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = LocalDimens.current
    val shapes = LocalTnShapes.current
    var text by rememberSaveable { mutableStateOf("") }

    fun send() {
        val message = text.trim()
        if (enabled && message.isNotEmpty()) {
            onSend(message)
            text = ""
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = dimens.spacingMd)
            .padding(bottom = dimens.spacingXs),
    ) {
        Surface(
            shape = shapes.xl,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.09f)
                .compositeOver(MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                TnTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = "Сообщение...",
                    modifier = Modifier.fillMaxWidth(),
                    enabled = enabled,
                    maxLines = 5,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { send() }),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = dimens.spacingSm,
                            end = dimens.spacingSm,
                            bottom = dimens.spacingSm,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(dimens.spacingXs),
                ) {
                    ActionButton(
                        onClickListener = {},
                        icon = TnIcons.Plus,
                        contentDescription = "Инструменты",
                    )
                    Spacer(Modifier.weight(1f))
                    ContextIndicator()
                    Spacer(Modifier.width(dimens.spacingXs))
                    ActionButton(
                        onClickListener = {},
                        icon = TnIcons.Mic,
                        contentDescription = "Голосовой ввод",
                    )
                    Spacer(Modifier.width(dimens.spacingXs))
                    val canSend = enabled && text.isNotBlank()
                    ActionButton(
                        onClickListener = ::send,
                        icon = TnIcons.Send,
                        contentDescription = "Отправить",
                        enabled = canSend,
                        shape = shapes.full,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (canSend) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                            },
                            contentColor = if (canSend) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                            },
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun ContextIndicator() {
    val dimens = LocalDimens.current
    val shapes = LocalTnShapes.current
    val contentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)

    Surface(
        shape = shapes.full,
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
        modifier = Modifier.clickable(onClick = {}),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = dimens.spacingMd,
                vertical = dimens.spacingSm,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.spacingXs),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(dimens.iconSm),
            ) {
                CircularProgressIndicator(
                    progress = { 0f },
                    modifier = Modifier.size(dimens.iconSm),
                    color = contentColor,
                    trackColor = contentColor.copy(alpha = 0.15f),
                    strokeWidth = 2.dp,
                )
            }
            Text(
                text = "Контекст --",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
            )
        }
    }
}
