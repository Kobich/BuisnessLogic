package com.engboost.buisnesslogic.api

import kotlinx.coroutines.flow.Flow

/**
 * Runs one configured message scenario at a time.
 *
 * The application should keep one instance for the duration of its process and collect
 * [messagesToUser] in exactly one place. A scenario stops its ticker when all configured
 * messages have been answered, skipped, or timed out.
 */
interface BusinessLogic {
    /** Event stream of message texts that the application should show to the user. */
    val messagesToUser: Flow<String>

    /** Prepares the module to accept a config. Repeated calls are ignored. */
    fun start()

    /** Loads an assets config. Calls made while another config is active are ignored. */
    fun loadConfig(configPath: String)

    /** Submits the current user answer. Blank, late, or unexpected messages are ignored. */
    fun sendByClient(message: String)
}
