package com.engboost.buisnesslogic.impl

import android.content.Context
import com.engboost.buisnesslogic.api.BusinessLogic
import com.engboost.buisnesslogic.impl.config.AssetBusinessLogicConfigLoader
import com.engboost.buisnesslogic.impl.core.BusinessLogicImpl
import com.engboost.buisnesslogic.impl.logging.AndroidBusinessLogicLogger
import com.engboost.buisnesslogic.impl.runtime.ExecutorTicker
import com.engboost.buisnesslogic.impl.runtime.SystemCurrentTimeProvider
import com.engboost.buisnesslogic.impl.storage.JsonFileAnswerStorage

object BusinessLogicFactory {
    fun create(context: Context): BusinessLogic {
        return BusinessLogicImpl(
            configLoader = AssetBusinessLogicConfigLoader(context.applicationContext),
            currentTimeProvider = SystemCurrentTimeProvider(),
            ticker = ExecutorTicker(),
            answerStorage = JsonFileAnswerStorage(context.applicationContext),
            logger = AndroidBusinessLogicLogger(),
        )
    }
}
