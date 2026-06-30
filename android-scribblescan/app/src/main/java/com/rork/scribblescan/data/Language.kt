package com.rork.scribblescan.data

/** Languages supported by the handwriting OCR engine. */
enum class Language(
    val code: String,
    val displayName: String,
    val nativeName: String,
    val flag: String,
) {
    AUTO("auto", "Auto-detect", "Auto", "✦"),
    ENGLISH("en", "English", "English", "🇬🇧"),
    VIETNAMESE("vi", "Vietnamese", "Tiếng Việt", "🇻🇳"),
    CHINESE("zh", "Chinese", "中文", "🇨🇳");

    /** Hint injected into the OCR prompt to steer the model. */
    val promptHint: String
        get() = when (this) {
            AUTO -> "The text may be in English, Vietnamese, or Chinese. Detect the language automatically."
            ENGLISH -> "The text is in English."
            VIETNAMESE -> "The text is in Vietnamese. Preserve all diacritical marks (dấu) precisely."
            CHINESE -> "The text is in Chinese (Simplified or Traditional). Preserve every character precisely."
        }
}
