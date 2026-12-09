package com.example.medicinereminder.repository

import com.example.medicinereminder.data.remote.OpenFdaClient
import retrofit2.HttpException
import java.io.IOException

/**
 * Looks up a plain-language "purpose" for a scanned medicine name via the openFDA drug label
 * API. openFDA only covers US-marketed drugs, so Indian brand names (e.g. "Dolo", "Crocin")
 * will often not be found by brand name - generic/substance name is tried as a fallback, but
 * there is no guarantee of a match. Returns NotFound rather than guessing when nothing comes
 * back: the whole point of using a structured database here is predictable, non-hallucinated
 * output, so silence beats a plausible-sounding wrong answer.
 */
object DrugInfoRepository {

    sealed class LookupResult {
        data class Found(val matchedName: String, val purpose: String) : LookupResult()
        object NotFound : LookupResult()
        object NetworkError : LookupResult()
    }

    suspend fun lookupPurpose(rawName: String): LookupResult {
        var sawNetworkError = false

        for ((field, term) in searchCandidates(rawName)) {
            try {
                val response = OpenFdaClient.api.searchLabel(search = "openfda.$field:\"$term\"")
                val result = response.results?.firstOrNull() ?: continue

                val purpose = firstNonBlank(result.purpose) ?: firstNonBlank(result.indications_and_usage)
                if (purpose != null) {
                    val matchedName = firstNonBlank(result.openfda?.brand_name)
                        ?: firstNonBlank(result.openfda?.generic_name)
                        ?: rawName
                    return LookupResult.Found(matchedName, toSentenceCase(purpose))
                }
            } catch (e: HttpException) {
                // openFDA returns 404 (not 200 + empty list) when a search matches nothing -
                // that's an expected "try the next candidate" outcome, not a real failure.
                if (e.code() != 404) sawNetworkError = true
            } catch (e: IOException) {
                sawNetworkError = true
            }
        }

        return if (sawNetworkError) LookupResult.NetworkError else LookupResult.NotFound
    }

    private fun searchCandidates(rawName: String): List<Pair<String, String>> {
        val cleaned = rawName.trim()
        val firstWord = cleaned.substringBefore(' ').trim()
        val fields = listOf("brand_name", "generic_name", "substance_name")
        val terms = listOfNotNull(
            cleaned.takeIf { it.isNotBlank() },
            firstWord.takeIf { it != cleaned && it.length >= 3 }
        )
        return terms.flatMap { term -> fields.map { field -> field to term } }
    }

    private fun firstNonBlank(values: List<String>?): String? =
        values?.firstOrNull { it.isNotBlank() }

    // openFDA's "purpose" field often embeds the SPL section header as literal text (e.g.
    // "Purpose Pain reliever/fever reducer"), which reads redundantly aloud - strip it.
    private val leadingSectionLabel = Regex("^(purpose|uses?)\\s*[:\\-]?\\s*", RegexOption.IGNORE_CASE)

    private fun toSentenceCase(text: String): String {
        val withoutLabel = text.trim().replaceFirst(leadingSectionLabel, "")
        val trimmed = withoutLabel.trim()
        return if (trimmed.isEmpty()) trimmed
        else trimmed.lowercase().replaceFirstChar { it.uppercase() }
    }
}
