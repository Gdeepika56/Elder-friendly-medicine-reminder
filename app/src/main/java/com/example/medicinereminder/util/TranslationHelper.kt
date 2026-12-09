package com.example.medicinereminder.util

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.tasks.await

/**
 * Translates English text on-device via ML Kit. The per-language model (tens of MB) is
 * downloaded once on first use and cached by ML Kit itself afterward - every call after that
 * is fully offline, no network, no per-use cost.
 */
object TranslationHelper {

    sealed class Result {
        data class Translated(val text: String) : Result()
        object Unsupported : Result()
        object Failed : Result()
    }

    suspend fun translateFromEnglish(text: String, targetLanguageCode: String): Result {
        if (targetLanguageCode == "en" || text.isBlank()) return Result.Translated(text)

        val targetMlKitLanguage = TranslateLanguage.fromLanguageTag(targetLanguageCode)
            ?: return Result.Unsupported

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(TranslateLanguage.ENGLISH)
            .setTargetLanguage(targetMlKitLanguage)
            .build()
        val translator = Translation.getClient(options)

        return try {
            translator.downloadModelIfNeeded(DownloadConditions.Builder().build()).await()
            Result.Translated(translator.translate(text).await())
        } catch (e: Exception) {
            Result.Failed
        } finally {
            translator.close()
        }
    }
}
