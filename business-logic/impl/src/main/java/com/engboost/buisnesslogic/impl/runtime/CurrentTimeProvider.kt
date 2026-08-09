package com.engboost.buisnesslogic.impl.runtime

import java.time.Instant

internal fun interface CurrentTimeProvider {
    fun now(): Instant
}
