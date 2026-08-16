package com.engboost.buisnesslogic.ui.session.v2.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.engboost.buisnesslogic.ui.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationAppBar(
    title: String,
    avatarLabel: String,
    onBackPressed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val background = colorResource(R.color.classic_dark_0)
    val textColor = colorResource(R.color.classic_dark_6)

    CenterAlignedTopAppBar(
        modifier = modifier,
        title = {
            Text(
                text = title,
                color = textColor,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
            )
        },
        navigationIcon = {
            IconButton(onClick = onBackPressed) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_left),
                    contentDescription = "Back to chats",
                    tint = textColor,
                )
            }
        },
        actions = {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(colorResource(R.color.accent_red)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = avatarLabel,
                    color = textColor,
                    fontSize = 20.sp,
                )
            }
        },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = background,
            navigationIconContentColor = textColor,
            titleContentColor = textColor,
            actionIconContentColor = textColor,
        ),
        windowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
        ),
    )
}
