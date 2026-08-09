package com.engboost.buisnesslogic.impl.logging

import android.util.Log

internal class AndroidBusinessLogicLogger : BusinessLogicLogger {
    override fun log(event: String) {
        Log.d("BusinessLogic", event)
    }
}
