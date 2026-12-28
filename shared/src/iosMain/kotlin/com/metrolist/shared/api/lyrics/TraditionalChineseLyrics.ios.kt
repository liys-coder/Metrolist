package com.metrolist.shared.api.lyrics

import com.metrolist.shared.model.LyricsEntry

internal actual val traditionalChineseLyricsConversionSupported: Boolean = false

internal actual fun simplifyTraditionalChineseLyrics(
    entries: List<LyricsEntry>,
    language: String?,
): List<LyricsEntry> = entries
