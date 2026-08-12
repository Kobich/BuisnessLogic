package com.engboost.buisnesslogic.ui.toolneuron.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButtonColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.engboost.buisnesslogic.ui.toolneuron.theme.DefaultTnShapes
import com.engboost.buisnesslogic.ui.toolneuron.theme.LocalDimens
import com.engboost.buisnesslogic.ui.toolneuron.theme.LocalTnShapes
import com.engboost.buisnesslogic.ui.toolneuron.model.ActionIcon
import com.engboost.buisnesslogic.ui.toolneuron.model.ActionItem

@Composable
fun ActionButton(
    onClickListener: () -> Unit,
    icon: ImageVector,
    contentDescription: String = "Description",
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = DefaultTnShapes.actionIcon,
    colors: IconButtonColors = IconButtonDefaults.filledIconButtonColors(
        containerColor = MaterialTheme.colorScheme.primary.copy(0.08f),
        contentColor = MaterialTheme.colorScheme.primary,
    ),
) {
    val dimens = LocalDimens.current
    FilledIconButton(
        onClick = onClickListener,
        enabled = enabled,
        colors = colors,
        shape = shape,
        modifier = modifier.size(dimens.actionIconSize),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.padding(dimens.actionIconPadding),
        )
    }
}

@Composable
fun ActionToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector,
    contentDescription: String = "Description",
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = DefaultTnShapes.actionIcon,
    colors: IconToggleButtonColors = IconButtonDefaults.filledIconToggleButtonColors(
        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
        contentColor = MaterialTheme.colorScheme.primary,
        checkedContainerColor = MaterialTheme.colorScheme.primary,
        checkedContentColor = MaterialTheme.colorScheme.onPrimary,
    ),
) {
    val dimens = LocalDimens.current
    FilledIconToggleButton(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        colors = colors,
        shape = shape,
        modifier = modifier.size(dimens.actionIconSize),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.padding(dimens.actionIconPadding),
        )
    }
}

@Composable
fun <T> ActionToggleGroup(
    items: List<T>,
    selectedItem: T,
    onItemSelected: (T) -> Unit,
    itemLabel: (T) -> String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: androidx.compose.ui.unit.Dp = LocalDimens.current.actionIconSize,
) {
    if (items.isEmpty()) return

    val shapes = LocalTnShapes.current
    val selectedIndex = items.indexOf(selectedItem).coerceAtLeast(0)

    Surface(
        modifier = modifier.fillMaxWidth().height(height),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
        shape = shapes.actionIcon,
    ) {
        BoxWithConstraints {
            val itemWidth = maxWidth / items.size
            val indicatorOffset by animateDpAsState(
                targetValue = itemWidth * selectedIndex,
                label = "toggleIndicatorOffset",
            )
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset + 2.dp)
                    .padding(vertical = 2.dp)
                    .width(itemWidth - 4.dp)
                    .height(height - 4.dp)
                    .background(MaterialTheme.colorScheme.primary, shapes.actionIcon),
            )
            Row(
                modifier = Modifier.fillMaxWidth().height(height),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEachIndexed { index, item ->
                    val isSelected = index == selectedIndex
                    val contentColor by animateColorAsState(
                        targetValue = when {
                            !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            isSelected -> MaterialTheme.colorScheme.onPrimary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        label = "toggleItemColor$index",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(height)
                            .clip(shapes.actionIcon)
                            .clickable(
                                enabled = enabled,
                                interactionSource = remember(index) { MutableInteractionSource() },
                                indication = null,
                                onClick = { onItemSelected(item) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = itemLabel(item),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = contentColor,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ActionTextButton(
    onClickListener: () -> Unit,
    icon: ImageVector,
    text: String,
    contentDescription: String = "Description",
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.filledTonalButtonColors(
        containerColor = MaterialTheme.colorScheme.primary.copy(0.08f),
        contentColor = MaterialTheme.colorScheme.primary,
    ),
    shape: Shape = DefaultTnShapes.actionIcon,
) {
    val dimens = LocalDimens.current
    FilledTonalButton(
        onClick = onClickListener,
        shape = shape,
        colors = colors,
        modifier = modifier.height(dimens.actionIconSize),
        contentPadding = PaddingValues(horizontal = 14.dp),
        enabled = enabled,
    ) {
        Icon(icon, contentDescription, modifier = Modifier.size(dimens.iconSm))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun InfoBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
    contentColor: Color = MaterialTheme.colorScheme.primary,
) {
    val dimens = LocalDimens.current
    val shapes = LocalTnShapes.current
    Surface(
        modifier = modifier.height(dimens.badgeHeight),
        color = containerColor,
        shape = shapes.full,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = dimens.spacingSm),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: @Composable (() -> Unit)? = null,
) {
    val dimens = LocalDimens.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(dimens.sectionHeaderHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
        action?.invoke()
    }
}

@Composable
fun MultiActionButton(
    actions: List<ActionItem>,
    modifier: Modifier = Modifier,
    shape: Shape = DefaultTnShapes.actionIcon,
    containerColor: Color = MaterialTheme.colorScheme.primary.copy(0.08f),
    contentColor: Color = MaterialTheme.colorScheme.primary,
    dividerColor: Color = MaterialTheme.colorScheme.outline.copy(0.25f),
) {
    val dimens = LocalDimens.current
    Surface(
        shape = shape,
        color = containerColor,
        modifier = modifier.height(dimens.actionIconSize),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            actions.forEachIndexed { index, action ->
                val tint = if (action.enabled) contentColor else contentColor.copy(alpha = 0.3f)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(dimens.actionIconSize)
                        .then(
                            if (action.enabled) {
                                Modifier.clickable(
                                    interactionSource = remember(index) { MutableInteractionSource() },
                                    indication = null,
                                    onClick = action.onClick,
                                )
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    if (action.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(dimens.actionIconSize - 4.dp),
                            color = tint,
                            strokeWidth = 2.dp,
                            trackColor = tint.copy(alpha = 0.15f),
                        )
                    }
                    val iconPadding = if (action.isLoading) {
                        dimens.actionIconPadding + 4.dp
                    } else {
                        dimens.actionIconPadding
                    }
                    when (val icon = action.icon) {
                        is ActionIcon.Vector -> Icon(
                            imageVector = icon.imageVector,
                            contentDescription = action.contentDescription,
                            tint = tint,
                            modifier = Modifier.padding(iconPadding),
                        )
                        is ActionIcon.Resource -> Icon(
                            painter = painterResource(icon.resId),
                            contentDescription = action.contentDescription,
                            tint = tint,
                            modifier = Modifier.padding(iconPadding),
                        )
                    }
                }
                if (index < actions.lastIndex) {
                    VerticalDivider(
                        modifier = Modifier.height(dimens.actionIconSize - 14.dp),
                        thickness = 1.dp,
                        color = dividerColor,
                    )
                }
            }
        }
    }
}
