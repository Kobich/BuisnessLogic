package com.engboost.buisnesslogic.ui.session

import android.content.Context
import android.util.TypedValue
import android.view.ContextThemeWrapper
import android.view.View
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.engboost.buisnesslogic.ui.R

private val LocalSessionContext = staticCompositionLocalOf<Context> { error("Missing SessionTheme") }

/** Shares the chat palette with optional host dialogs. SessionChatUi applies this itself. */
@Composable
fun SessionTheme(
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val host = LocalContext.current
    val themed = remember(host, isDarkTheme) {
        ContextThemeWrapper(host, if (isDarkTheme) R.style.Classic_Dark else R.style.Classic_Light)
    }
    val colors = remember(themed) {
        fun color(attr: Int): Color {
            val value = TypedValue()
            check(themed.theme.resolveAttribute(attr, value, true))
            return Color(value.data)
        }

        val base = if (isDarkTheme) darkColorScheme() else lightColorScheme()
        val background = color(android.R.attr.colorBackground)
        val text = color(android.R.attr.textColorPrimary)
        val secondary = color(android.R.attr.textColorTertiary)
        val panel = color(R.attr.backgroundSecondary)
        base.copy(
            background = background,
            onBackground = text,
            surface = background,
            onSurface = text,
            surfaceContainer = panel,
            surfaceContainerHigh = panel,
            surfaceVariant = color(R.attr.input_bar_button_background),
            onSurfaceVariant = secondary,
            outline = secondary,
            primary = color(R.attr.accentText),
            onPrimary = background,
        )
    }
    CompositionLocalProvider(LocalSessionContext provides themed) {
        MaterialTheme(colorScheme = colors, content = content)
    }
}

// XML attributes are resolved at inflation, so a live mode change needs a fresh view.
@Composable
internal fun SessionAndroidView(
    modifier: Modifier,
    factory: (Context) -> View,
    update: (View) -> Unit,
) {
    val themed = LocalSessionContext.current
    key(themed) {
        AndroidView(factory = { factory(themed) }, modifier = modifier, update = update)
    }
}
