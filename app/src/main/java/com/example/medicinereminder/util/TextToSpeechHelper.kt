package com.example.medicinereminder.util

import android.content.Context
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import kotlin.coroutines.resume


class TextToSpeechHelper(private val context: Context) {

    private var tts: TextToSpeech? = null

    enum class SpeakResult { SPOKEN, LANGUAGE_UNAVAILABLE }

    // locale defaults to US English (the original behavior) for callers that don't care -
    // AlarmActivity and ScanMedicineScreen now pass the user's selected language instead.
    suspend fun speak(text: String, locale: Locale = Locale.US): SpeakResult {
        return suspendCancellableCoroutine { cont ->
            tts = TextToSpeech(context) { status ->
                if (status != TextToSpeech.SUCCESS) {
                    if (cont.isActive) cont.resume(SpeakResult.LANGUAGE_UNAVAILABLE)
                    return@TextToSpeech
                }

                // Not every device ships every language's voice data - speaking text in a
                // locale with no installed voice either silently falls back to the system
                // default or reads it in the wrong accent, both worse than telling the caller.
                val availability = tts?.isLanguageAvailable(locale) ?: TextToSpeech.LANG_NOT_SUPPORTED
                if (availability < TextToSpeech.LANG_AVAILABLE) {
                    if (cont.isActive) cont.resume(SpeakResult.LANGUAGE_UNAVAILABLE)
                    return@TextToSpeech
                }

                tts?.language = locale
                tts?.setSpeechRate(0.9f)
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "MEDICINE_TTS")

                if (cont.isActive) cont.resume(SpeakResult.SPOKEN)
            }
            cont.invokeOnCancellation {
                tts?.stop()
                tts?.shutdown()
            }
        }
    }

    fun shutdown(){
        tts?.stop()
        tts?.shutdown()
    }
}
