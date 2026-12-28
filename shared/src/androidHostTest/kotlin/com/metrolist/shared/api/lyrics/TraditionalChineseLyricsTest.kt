package com.metrolist.shared.api.lyrics

import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.model.WordTimestamp
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [35])
class TraditionalChineseLyricsTest {
    @Test
    fun simplifiesTraditionalChineseWithoutChangingOtherScripts() {
        val samples =
            listOf(
                "連點頭都不肯" to "连点头都不肯",
                "不肯與我同葬青春" to "不肯与我同葬青春",
                "卻只見你緊閉的雙唇" to "却只见你紧闭的双唇",
                "愛與夢想" to "爱与梦想",
                "已经是简体中文" to "已经是简体中文",
                "Hello 愛與夢想  world" to "Hello 爱与梦想  world",
                "Hello, world!" to "Hello, world!",
                "안녕하세요" to "안녕하세요",
                "夢を見て、愛を歌う" to "夢を見て、愛を歌う",
            )
        for ((original, expected) in samples) {
            val entry = LyricsEntry(time = 0, text = original)
            assertEquals(expected, simplifyTraditionalChineseLyrics(listOf(entry), null).single().text)
        }
        val japanese = listOf(LyricsEntry(time = 0, text = "東京大学"), LyricsEntry(time = 1000, text = "夢を見た"))
        assertSame(japanese, simplifyTraditionalChineseLyrics(japanese, null))
        val kanjiOnly = listOf(LyricsEntry(time = 0, text = "東京大学"))
        assertSame(kanjiOnly, simplifyTraditionalChineseLyrics(kanjiOnly, "ja"))
    }

    @Test
    fun retainsLineWordTimingBackgroundAndEnrichment() {
        val words =
            listOf(
                WordTimestamp("愛", 1.0, 1.3, hasTrailingSpace = false),
                WordTimestamp("與", 1.3, 1.6, hasTrailingSpace = true),
                WordTimestamp("夢想", 1.6, 2.0, hasTrailingSpace = false),
                WordTimestamp("夢", 1.1, 1.4, hasTrailingSpace = false, isBackground = true),
                WordTimestamp("想", 1.4, 2.0, hasTrailingSpace = false, isBackground = true),
            )
        val romanizedWords =
            words.mapIndexed { index, word -> word.copy(text = listOf("ai", "yu", "mengxiang", "meng", "xiang")[index]) }
        val entry =
            LyricsEntry(
                time = 1000,
                text = "愛與 夢想",
                words = words,
                backgroundText = "夢想",
                endTime = 2000,
                agent = "lead",
                translatedText = "Love and dreams",
                romanizedText = "ai yu mengxiang",
                romanizedWords = romanizedWords,
                backgroundTranslatedText = "Dreams",
                isAiTranslation = true,
            )
        val original = listOf(entry, entry.copy(time = 3000, endTime = 4000))
        val converted = simplifyTraditionalChineseLyrics(original, "zh-Hant")
        val expectedWords = words.mapIndexed { index, word -> word.copy(text = listOf("爱", "与", "梦想", "梦", "想")[index]) }
        val expected = entry.copy(text = "爱与 梦想", words = expectedWords, backgroundText = "梦想")
        assertEquals(listOf(expected, expected.copy(time = 3000, endTime = 4000)), converted)
        assertEquals("愛與 夢想", original.first().text)
        assertEquals(words, original.first().words)
        val lineOnly = listOf(LyricsEntry(time = 2500, text = "愛與夢想", endTime = 3300, isBackground = true))
        assertEquals(lineOnly.single().copy(text = "爱与梦想"), simplifyTraditionalChineseLyrics(lineOnly, "zh").single())
    }

    @Test
    fun reusesDisplayResultAcrossSettingChangesWithoutChangingOriginal() {
        val original = listOf(LyricsEntry(time = 0, text = "愛與夢想"))
        val source = LyricsDisplaySource(original, "zh")
        val off = LyricsDisplayResult().update(source, enabled = false)
        assertSame(original, off.forSource(original, enabled = false))
        val on = off.update(source, enabled = true)
        assertEquals("爱与梦想", on.forSource(original, enabled = true).single().text)
        assertSame(on, on.update(source, enabled = false))
        assertSame(original, on.forSource(original, enabled = false))
        assertSame(on, on.update(source, enabled = true))
        assertEquals("愛與夢想", original.single().text)
        val next = listOf(LyricsEntry(time = 0, text = "Hello"))
        assertSame(next, on.forSource(next, enabled = true))
    }

    @Test
    @Config(manifest = Config.NONE, sdk = [28])
    fun olderAndroidRetainsOriginal() {
        val original = listOf(LyricsEntry(time = 0, text = "愛與夢想"))
        assertSame(original, simplifyTraditionalChineseLyrics(original, "zh"))
    }
}
