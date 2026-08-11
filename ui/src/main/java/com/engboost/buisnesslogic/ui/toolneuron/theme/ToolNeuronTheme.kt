package com.engboost.buisnesslogic.ui.toolneuron.theme

import android.annotation.SuppressLint
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight

private val ToolNeuronTypography = Typography().let { typography ->
    typography.copy(
        displayLarge = typography.displayLarge.copy(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.Light),
        displayMedium = typography.displayMedium.copy(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.Light),
        displaySmall = typography.displaySmall.copy(fontFamily = FigtreeFontFamily),
        headlineLarge = typography.headlineLarge.copy(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.SemiBold),
        headlineMedium = typography.headlineMedium.copy(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.SemiBold),
        headlineSmall = typography.headlineSmall.copy(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.Medium),
        titleLarge = typography.titleLarge.copy(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.SemiBold),
        titleMedium = typography.titleMedium.copy(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.Medium),
        titleSmall = typography.titleSmall.copy(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.Medium),
        bodyLarge = typography.bodyLarge.copy(fontFamily = FigtreeFontFamily),
        bodyMedium = typography.bodyMedium.copy(fontFamily = FigtreeFontFamily),
        bodySmall = typography.bodySmall.copy(fontFamily = FigtreeFontFamily),
        labelLarge = typography.labelLarge.copy(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.SemiBold),
        labelMedium = typography.labelMedium.copy(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.SemiBold),
        labelSmall = typography.labelSmall.copy(fontFamily = FigtreeFontFamily, fontWeight = FontWeight.Medium),
    )
}

@SuppressLint("ConfigurationScreenWidthHeight")
@Composable
fun ToolNeuronTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val screenWidth = LocalConfiguration.current.screenWidthDp
    val dimens = when {
        screenWidth < 600 -> CompactDimens
        screenWidth < 840 -> MediumDimens
        else -> ExpandedDimens
    }
    val colorScheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        if (darkTheme) darkColorScheme() else lightColorScheme()
    }

    CompositionLocalProvider(
        LocalDimens provides dimens,
        LocalTnShapes provides DefaultTnShapes,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ToolNeuronTypography,
            content = content,
        )
    }
}
