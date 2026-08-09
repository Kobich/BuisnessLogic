package com.engboost.buisnesslogic.impl.config

internal fun interface BusinessLogicConfigLoader {
    fun load(configPath: String): BusinessLogicConfig
}
