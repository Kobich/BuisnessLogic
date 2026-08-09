package com.engboost.buisnesslogic.impl.runtime

import java.time.Duration

internal interface Ticker {
    fun start(interval: Duration, action: () -> Unit)

    fun stop()
}
