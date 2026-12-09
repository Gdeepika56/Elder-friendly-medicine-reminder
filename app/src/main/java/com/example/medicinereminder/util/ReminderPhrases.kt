package com.example.medicinereminder.util

import java.util.Locale

/**
 * The spoken reminder sentence is always the same fixed template with only the medicine name
 * substituted, so it's hand-translated once per supported language here rather than run
 * through on-device ML Kit Translation on every alarm - faster, works with zero model
 * download, and avoids translation-quality drift on something spoken aloud many times a day.
 *
 * IMPORTANT: these translations (notably Hindi, Telugu, Arabic, Chinese) are a reasonable
 * best effort, not reviewed by native speakers. Have a native speaker verify each one before
 * relying on this for real study participants.
 */
object ReminderPhrases {

    fun reminderText(languageCode: String, medicineName: String): String = when (languageCode) {
        "es" -> "Recordatorio. Por favor, tome su medicina $medicineName ahora."
        "hi" -> "अनुस्मारक. कृपया अभी अपनी दवा $medicineName लें।"
        "te" -> "రిమైండర్. దయచేసి ఇప్పుడు మీ మందు $medicineName తీసుకోండి."
        "fr" -> "Rappel. Veuillez prendre votre médicament $medicineName maintenant."
        "de" -> "Erinnerung. Bitte nehmen Sie jetzt Ihr Medikament $medicineName."
        "pt" -> "Lembrete. Por favor, tome o seu remédio $medicineName agora."
        "ar" -> "تذكير. من فضلك تناول دواء $medicineName الآن."
        "zh" -> "提醒。请现在服用您的药物 $medicineName。"
        else -> "Reminder. Please take your medicine $medicineName now."
    }

    fun localeFor(languageCode: String): Locale =
        if (languageCode.isBlank()) Locale.US else Locale.forLanguageTag(languageCode)
}
