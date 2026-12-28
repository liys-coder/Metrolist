package com.metrolist.shared.api.lyrics

import android.icu.text.Transliterator
import android.icu.text.UnicodeSet
import android.icu.util.LocaleData
import android.icu.util.ULocale
import android.os.Build
import androidx.annotation.RequiresApi
import com.metrolist.shared.model.LyricsEntry
import meow.nyx.glyphmind.LanguageDetector

internal actual val traditionalChineseLyricsConversionSupported: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

internal actual fun simplifyTraditionalChineseLyrics(
    entries: List<LyricsEntry>,
    language: String?,
): List<LyricsEntry> =
    if (!traditionalChineseLyricsConversionSupported || entries.isEmpty()) {
        entries
    } else {
        try {
            AndroidChineseLyricsConverter.simplify(entries, language)
        } catch (_: Exception) {
            entries
        }
    }

@RequiresApi(Build.VERSION_CODES.Q)
private object AndroidChineseLyricsConverter {
    private val han = UnicodeSet("[:Han:]").freeze()
    private val kana = UnicodeSet("[[:Hiragana:][:Katakana:]\\uFF66-\\uFF9F]").freeze()
    private val hangul = UnicodeSet("[:Hangul:]").freeze()
    private val japanese = LocaleData.getInstance(ULocale.JAPANESE).getExemplarSet(0, LocaleData.ES_STANDARD).freeze()
    private val converter = Transliterator.getInstance("Traditional-Simplified").apply { filter = han }

    // ICU transliterators are mutable and not guaranteed to be thread-safe.
    private fun convert(text: String): String = synchronized(converter) { converter.transliterate(text) }

    private fun withoutOtherScripts(text: String): String =
        buildString {
            text.codePoints().forEach { point ->
                if (han.contains(point)) appendCodePoint(point) else append(' ')
            }
        }

    private fun detectedLanguage(text: String): String? =
        if (LanguageDetector.isReady) LanguageDetector.detect(withoutOtherScripts(text)).language else null

    private fun isChineseLanguage(language: String?): Boolean =
        language?.lowercase()?.replace('_', '-')?.substringBefore('-') in setOf("zh", "cmn", "yue", "zho", "chi")

    fun simplify(
        entries: List<LyricsEntry>,
        language: String?,
    ): List<LyricsEntry> {
        val languageCode = language?.lowercase()?.replace('_', '-')?.substringBefore('-')
        if (languageCode in setOf("ja", "jpn", "ko", "kor")) return entries

        val songText =
            entries.joinToString("\n") { entry ->
                entry.text + "\n" + entry.backgroundText.orEmpty() +
                    "\n" + entry.words.orEmpty().joinToString("") { it.text }
            }
        if (!han.containsSome(songText)) return entries

        val chineseMetadata = isChineseLanguage(language)
        val containsKana = kana.containsSome(songText)
        val detectedSong = if (chineseMetadata || containsKana) null else detectedLanguage(songText)
        // The existing detector needs downloaded data; never download it for this feature.
        // Without it, distinguish Chinese from ambiguous Japanese Han by the whole song's script.
        val chineseContext =
            chineseMetadata ||
                (
                    !containsKana && detectedSong != "ja" &&
                        (
                            isChineseLanguage(detectedSong) ||
                                songText.codePoints().anyMatch { han.contains(it) && !japanese.contains(it) }
                        )
                )

        val cache = mutableMapOf<String, Boolean>()

        fun shouldConvert(text: String): Boolean =
            cache.getOrPut(text) {
                if (!han.containsSome(text) || kana.containsSome(text) || hangul.containsSome(text)) {
                    false
                } else if (chineseMetadata) {
                    true
                } else {
                    when (val detected = detectedLanguage(text)) {
                        "ja", "ko" -> false
                        else -> isChineseLanguage(detected) || chineseContext
                    }
                }
            }

        val convertedText = mutableMapOf<String, String>()

        fun cachedConvert(text: String): String = convertedText.getOrPut(text) { convert(text) }

        val converted = entries.map { it.simplifyDisplayText(::cachedConvert, ::shouldConvert) }
        return if (converted == entries) entries else converted
    }
}
