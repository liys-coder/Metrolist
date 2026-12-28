package com.metrolist.shared.api.lyrics

import com.metrolist.shared.model.LyricsEntry

internal expect val traditionalChineseLyricsConversionSupported: Boolean

internal expect fun simplifyTraditionalChineseLyrics(
    entries: List<LyricsEntry>,
    language: String?,
): List<LyricsEntry>

internal data class LyricsDisplaySource(
    val entries: List<LyricsEntry> = emptyList(),
    val language: String? = null,
)

internal data class LyricsDisplayResult(
    val source: LyricsDisplaySource = LyricsDisplaySource(),
    val simplified: List<LyricsEntry>? = null,
) {
    fun forSource(
        entries: List<LyricsEntry>,
        enabled: Boolean,
    ): List<LyricsEntry> = if (enabled && source.entries == entries) simplified ?: entries else entries

    fun update(
        next: LyricsDisplaySource,
        enabled: Boolean,
    ): LyricsDisplayResult =
        if (source == next && (simplified != null || !enabled)) {
            this
        } else {
            LyricsDisplayResult(next, if (enabled) simplifyTraditionalChineseLyrics(next.entries, next.language) else null)
        }
}

/** Changes display text only. Keep each timed vocal's original UTF-16 offsets and spacing. */
internal fun LyricsEntry.simplifyDisplayText(
    convert: (String) -> String,
    shouldConvert: (String) -> Boolean,
): LyricsEntry {
    val originalWords = words.orEmpty()
    val convertedWords = words?.toMutableList()

    fun convertVocal(
        text: String?,
        background: Boolean,
    ): String? {
        val indices = originalWords.indices.filter { originalWords[it].isBackground == background }
        val vocal = indices.map(originalWords::get)
        val assembled = vocal.joinToString("") { it.text + if (it.hasTrailingSpace) " " else "" }
        val source = text?.takeIf(String::isNotBlank) ?: assembled
        if (source.isBlank() || !shouldConvert(source)) return text

        val convertedText = text?.let(convert)
        val convertedVocal = convert(assembled)

        fun preservesOffsets(
            original: String,
            converted: String,
        ): Boolean =
            original.length == converted.length &&
                original.indices.all {
                    (!original[it].isWhitespace() && !converted[it].isWhitespace()) || original[it] == converted[it]
                }

        if (text != null && convertedText != null && !preservesOffsets(text, convertedText)) return text
        if (!preservesOffsets(assembled, convertedVocal)) return text
        // Do not split a phrase differently in the line and in the timed words.
        if (text != null && text.trim() == assembled.trim() && convertedText?.trim() != convertedVocal.trim()) return text

        var offset = 0
        for (index in indices) {
            val word = originalWords[index]
            val end = offset + word.text.length
            val convertedWord = convertedVocal.substring(offset, end)
            if (convertedWord != word.text) convertedWords?.set(index, word.copy(text = convertedWord))
            offset = end + if (word.hasTrailingSpace) 1 else 0
        }
        return convertedText
    }

    val main = convertVocal(text, background = false) ?: text
    val background = convertVocal(backgroundText, background = true)
    if (main == text && background == backgroundText && convertedWords == words) return this

    // A provider may use the original text as a romanization/translation fallback.
    // Keep actual translations and readings, but don't expose that fallback as a second line.
    val alignedRomanizedWords =
        romanizedWords?.mapIndexed { index, word ->
            val original = words?.getOrNull(index)
            val simplified = convertedWords?.getOrNull(index)
            if (original != null && simplified != null && word.text == original.text &&
                word.startTime == original.startTime && word.endTime == original.endTime &&
                word.isBackground == original.isBackground
            ) {
                word.copy(text = simplified.text)
            } else {
                word
            }
        }

    return copy(
        text = main,
        words = convertedWords,
        backgroundText = background,
        romanizedText = if (romanizedText == text) main else romanizedText,
        romanizedWords = alignedRomanizedWords,
        translatedText = if (translatedText == text) main else translatedText,
        backgroundTranslatedText =
            if (backgroundTranslatedText != null && backgroundTranslatedText == backgroundText) background else backgroundTranslatedText,
    )
}
