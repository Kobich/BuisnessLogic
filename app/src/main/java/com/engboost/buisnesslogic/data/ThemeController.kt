package com.engboost.buisnesslogic.data

import android.content.Context
import com.engboost.buisnesslogic.ui.toolneuron.theme.ColorPalette
import com.engboost.buisnesslogic.ui.toolneuron.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ThemeController(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    private val mutableMode = MutableStateFlow(readMode())
    val mode: StateFlow<ThemeMode> = mutableMode.asStateFlow()

    private val mutablePalette = MutableStateFlow(readPalette())
    val palette: StateFlow<ColorPalette> = mutablePalette.asStateFlow()

    fun setMode(value: ThemeMode) {
        preferences.edit().putString(KEY_MODE, value.name).apply()
        mutableMode.value = value
    }

    fun setPalette(value: ColorPalette) {
        preferences.edit().putString(KEY_PALETTE, value.name).apply()
        mutablePalette.value = value
    }

    private fun readMode(): ThemeMode {
        val value = preferences.getString(KEY_MODE, ThemeMode.SYSTEM.name)
        return runCatching { ThemeMode.valueOf(value.orEmpty()) }.getOrDefault(ThemeMode.SYSTEM)
    }

    private fun readPalette(): ColorPalette {
        val value = preferences.getString(KEY_PALETTE, ColorPalette.DYNAMIC.name)
        return runCatching { ColorPalette.valueOf(value.orEmpty()) }.getOrDefault(ColorPalette.DYNAMIC)
    }

    private companion object {
        const val PREFERENCES_NAME = "tool-neuron-ui"
        const val KEY_MODE = "theme_mode"
        const val KEY_PALETTE = "theme_palette"
    }
}
