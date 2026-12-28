package com.metrolist.shared.ui.components.lyrics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.metrolist.shared.api.lyrics.traditionalChineseLyricsConversionSupported
import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.viewmodels.PlayerViewModel

@Composable
internal fun displayedLyrics(
    viewModel: PlayerViewModel,
    original: List<LyricsEntry>,
): List<LyricsEntry> {
    if (!traditionalChineseLyricsConversionSupported) return original
    val display by viewModel.lyricsDisplay.collectAsState()
    return display.forSource(original, Settings.shared.lyricsConvertTraditionalChinese)
}
