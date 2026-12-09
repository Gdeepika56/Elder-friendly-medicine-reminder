package com.example.medicinereminder.util

data class SupportedLanguage(val code: String, val displayName: String)

// BCP-47 codes, chosen to match both ML Kit Translate's supported set and Android TTS's
// common voice coverage - the same code drives both once that pipeline is wired in.
object SupportedLanguages {
    val all = listOf(
        SupportedLanguage("en", "English"),
        SupportedLanguage("es", "Español (Spanish)"),
        SupportedLanguage("hi", "हिंदी (Hindi)"),
        SupportedLanguage("te", "తెలుగు (Telugu)"),
        SupportedLanguage("fr", "Français (French)"),
        SupportedLanguage("de", "Deutsch (German)"),
        SupportedLanguage("pt", "Português (Portuguese)"),
        SupportedLanguage("ar", "العربية (Arabic)"),
        SupportedLanguage("zh", "中文 (Chinese)")
    )

    fun displayNameFor(code: String): String =
        all.firstOrNull { it.code == code }?.displayName ?: code
}
