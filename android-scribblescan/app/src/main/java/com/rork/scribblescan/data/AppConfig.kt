package com.rork.scribblescan.data

import com.rork.scribblescan.Config

/**
 * Resolves runtime configuration from the auto-generated [Config.allValues] map,
 * with safe fallbacks so the app degrades gracefully if a value is missing.
 */
object AppConfig {

    val toolkitUrl: String
        get() = (Config.allValues["EXPO_PUBLIC_TOOLKIT_URL"] ?: "https://toolkit.rork.com")
            .trimEnd('/')

    val toolkitSecretKey: String
        get() = Config.allValues["EXPO_PUBLIC_RORK_TOOLKIT_SECRET_KEY"] ?: ""

    val hasCredentials: Boolean
        get() = toolkitSecretKey.isNotBlank()
}
