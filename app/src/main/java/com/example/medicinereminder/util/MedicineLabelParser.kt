package com.example.medicinereminder.util

/**
 * Best-effort heuristic parser for OCR output from a medicine strip/bottle - not real NLP
 * (that's the next research phase). It looks for a dosage-shaped token (e.g. "500mg") as the
 * signal that this is actually a medicine label at all, and takes the first plausible text
 * line as the medicine name. Deliberately conservative: returns null rather than guess when
 * the scanned text doesn't look medicine-related, so the caller can ask the user to rescan
 * instead of silently filling the form with garbage.
 */
object MedicineLabelParser {

    data class ParsedLabel(val name: String, val dosage: String)

    private val dosagePattern = Regex(
        "\\b\\d+(\\.\\d+)?\\s?(mg|mcg|ml|g|iu)\\b",
        RegexOption.IGNORE_CASE
    )

    fun parse(rawText: String): ParsedLabel? {
        if (rawText.isBlank()) return null

        val dosageMatch = dosagePattern.find(rawText) ?: return null

        val name = rawText.lines()
            .map { it.trim() }
            .firstOrNull { line ->
                line.length in 3..40 &&
                    line.count { it.isLetter() } >= 3 &&
                    !dosagePattern.containsMatchIn(line)
            } ?: return null

        return ParsedLabel(
            name = name,
            dosage = dosageMatch.value.replace(" ", "").uppercase()
        )
    }
}
