package com.engboost.buisnesslogic.ui.toolneuron.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration

private const val EXPANDED_WIDTH_THRESHOLD_DP = 840

val LocalIsExpandedLayout = staticCompositionLocalOf { false }

@Composable
@ReadOnlyComposable
fun rememberIsExpandedScreen(): Boolean {
    return LocalConfiguration.current.screenWidthDp >= EXPANDED_WIDTH_THRESHOLD_DP
}

@Composable
fun ProvideWindowMetrics(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalIsExpandedLayout provides rememberIsExpandedScreen(),
        content = content,
    )
}
