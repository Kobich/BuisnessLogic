package com.engboost.buisnesslogic.impl.runtime

import java.time.Instant

internal class SystemCurrentTimeProvider : CurrentTimeProvider {
    override fun now(): Instant = Instant.now()
}
