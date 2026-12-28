@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.shared.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.active
import com.metrolist.shared.generated.resources.cast
import com.metrolist.shared.generated.resources.device_connect_title
import com.metrolist.shared.generated.resources.fullscreen
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.generated.resources.shuffle
import com.metrolist.shared.generated.resources.sleep_timer
import com.metrolist.shared.generated.resources.subtitles
import com.metrolist.shared.generated.resources.video_viewer
import com.metrolist.shared.model.RepeatMode
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.LocalIsTv
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.navigation.navigationPopupSource
import com.metrolist.shared.ui.tv.tvFocusHighlight
import org.jetbrains.compose.resources.stringResource

@Composable
fun PlayerConnectedButtonGroup(
    onQueueClick: () -> Unit,
    onLyricsClick: (() -> Unit)?,
    isLyricsActive: Boolean = false,
    isQueueActive: Boolean = false,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onFullscreenClick: (() -> Unit)? = null,
    isFullscreen: Boolean = false,
    onShuffleClick: (() -> Unit)? = null,
    isShuffled: Boolean = false,
    onRepeatClick: (() -> Unit)? = null,
    repeatMode: RepeatMode = RepeatMode.OFF,
    onSleepTimerClick: (() -> Unit)? = null,
    isSleepTimerActive: Boolean = false,
    sleepTimerDisplay: String? = null,
    sleepTimerContentDescription: String? = null,
    onVideoClick: (() -> Unit)? = null,
    isVideoActive: Boolean = false,
    isVideoEnabled: Boolean = true,
    onSubtitleClick: (() -> Unit)? = null,
    isSubtitleActive: Boolean = false,
    onCastClick: (() -> Unit)? = null,
    isCasting: Boolean = false,
    onDeviceConnectClick: (() -> Unit)? = null,
    isDeviceConnectActive: Boolean = false,
    touchTarget: Dp = 40.dp,
    buttonWidth: Dp = playerGroupButtonWidth(touchTarget),
    transparentContainer: Boolean = false,
    contentColor: Color? = null,
) {
    val iconSize = if (compact) 20.dp else 24.dp
    val effectiveButtonWidth = if (transparentContainer) minOf(buttonWidth, touchTarget + 4.dp) else buttonWidth
    val baseContentColor = contentColor ?: adaptivePlayerControlContentColor()
    val inactiveContentColor = baseContentColor.copy(alpha = 0.68f)
    val useBlend = !transparentContainer || baseContentColor.luminance() >= 0.5f

    val actions =
        listOfNotNull(
            PlayerControlAction(
                icon = MetrolistIcons.AutoMirrored.Rounded.QueueMusic,
                contentDescription = stringResource(Res.string.queue),
                onClick = onQueueClick,
                checked = isQueueActive,
            ),
            onSleepTimerClick?.let {
                PlayerControlAction(
                    icon = MetrolistIcons.Default.Bedtime,
                    contentDescription = sleepTimerContentDescription ?: stringResource(Res.string.sleep_timer),
                    onClick = it,
                    checked = isSleepTimerActive,
                    text = sleepTimerDisplay,
                )
            },
            onShuffleClick?.let {
                PlayerControlAction(
                    icon = MetrolistIcons.Rounded.Shuffle,
                    contentDescription = stringResource(Res.string.shuffle),
                    onClick = it,
                    checked = isShuffled,
                )
            },
            onLyricsClick?.let {
                PlayerControlAction(
                    icon = MetrolistIcons.Default.Lyrics,
                    contentDescription = stringResource(Res.string.lyrics),
                    onClick = it,
                    checked = isLyricsActive,
                )
            },
            onRepeatClick?.let {
                PlayerControlAction(
                    icon = if (repeatMode == RepeatMode.ONE) MetrolistIcons.Rounded.RepeatOne else MetrolistIcons.Rounded.Repeat,
                    contentDescription = repeatContentDescription(repeatMode),
                    onClick = it,
                    checked = repeatMode != RepeatMode.OFF,
                )
            },
            onCastClick?.takeIf { !LocalIsTv.current && Settings.shared.isPlayerCastButtonVisible }?.let {
                PlayerControlAction(
                    icon = MetrolistIcons.Outlined.Cast,
                    contentDescription = stringResource(Res.string.cast),
                    onClick = it,
                    checked = isCasting,
                )
            },
            onDeviceConnectClick?.let {
                PlayerControlAction(
                    icon =
                        if (isDeviceConnectActive) {
                            MetrolistIcons.Filled.Devices
                        } else {
                            MetrolistIcons.Outlined.Devices
                        },
                    contentDescription = stringResource(Res.string.device_connect_title),
                    onClick = it,
                    checked = isDeviceConnectActive,
                )
            },
            onVideoClick?.takeIf { Settings.shared.showPlayerVideoButton }?.let {
                PlayerControlAction(
                    icon = MetrolistIcons.Filled.Movie,
                    contentDescription = stringResource(Res.string.video_viewer),
                    onClick = it,
                    checked = isVideoActive,
                    enabled = isVideoEnabled,
                )
            },
            onSubtitleClick?.let {
                PlayerControlAction(
                    icon = MetrolistIcons.Default.ClosedCaption,
                    contentDescription = stringResource(Res.string.subtitles),
                    onClick = it,
                    checked = isSubtitleActive,
                )
            },
            onFullscreenClick?.let {
                PlayerControlAction(
                    icon = if (isFullscreen) MetrolistIcons.Default.FullscreenExit else MetrolistIcons.Default.Fullscreen,
                    contentDescription = stringResource(Res.string.fullscreen),
                    onClick = it,
                    checked = isFullscreen,
                )
            },
        )

    if (actions.isEmpty()) return

    ButtonGroup(
        overflowIndicator = { menuState ->
            if (transparentContainer) {
                CompositionLocalProvider(LocalContentColor provides inactiveContentColor) {
                    ButtonGroupDefaults.OverflowIndicator(menuState)
                }
            } else {
                ButtonGroupDefaults.OverflowIndicator(menuState)
            }
        },
        expandedRatio = 1f,
        horizontalArrangement =
            Arrangement.spacedBy(if (transparentContainer) 4.dp else ButtonGroupDefaults.ConnectedSpaceBetween),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.height(touchTarget).then(if (useBlend) Modifier.playerControlBlend() else Modifier),
    ) {
        actions.forEachIndexed { index, action ->
            customItem(
                buttonGroupContent = {
                    val leading = index == 0
                    val trailing = index == actions.lastIndex
                    val isChecked = action.checked == true
                    val focusShape = if (transparentContainer) CircleShape else playerGroupButtonShapes(leading, trailing).shape
                    PlayerGroupToggleButton(
                        checked = isChecked,
                        onCheckedChange = { action.onClick() },
                        leading = leading,
                        trailing = trailing,
                        height = touchTarget,
                        enabled = action.enabled,
                        transparentContainer = transparentContainer,
                        contentColor = inactiveContentColor,
                        checkedContentColor = baseContentColor,
                        contentPadding =
                            if (action.text != null) {
                                PaddingValues(horizontal = 8.dp)
                            } else {
                                PaddingValues(0.dp)
                            },
                        modifier =
                            Modifier
                                .navigationPopupSource()
                                .then(
                                    if (action.text != null) {
                                        Modifier.widthIn(min = effectiveButtonWidth)
                                    } else {
                                        Modifier.width(effectiveButtonWidth)
                                    },
                                ).tvFocusHighlight(
                                    focusShape,
                                    color = if (transparentContainer) baseContentColor else MaterialTheme.colorScheme.primary,
                                    bringIntoView = false,
                                ),
                    ) {
                        if (action.text != null) {
                            Text(
                                text = action.text,
                                modifier = Modifier.semantics { contentDescription = action.contentDescription },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (transparentContainer && isChecked) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                            )
                        } else if (transparentContainer) {
                            val indicatorProgress by animateFloatAsState(
                                targetValue = if (isChecked) 1f else 0f,
                                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                                label = "playerControlActiveDot",
                            )
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = action.icon,
                                    contentDescription = action.contentDescription,
                                    modifier = Modifier.size(iconSize),
                                )
                                if (indicatorProgress > 0f) {
                                    Box(
                                        modifier =
                                            Modifier
                                                .align(Alignment.BottomCenter)
                                                .padding(bottom = 1.dp)
                                                .size(4.dp)
                                                .graphicsLayer {
                                                    alpha = indicatorProgress
                                                    scaleX = 0.5f + 0.5f * indicatorProgress
                                                    scaleY = 0.5f + 0.5f * indicatorProgress
                                                }.clip(CircleShape)
                                                .background(baseContentColor),
                                    )
                                }
                            }
                        } else {
                            Icon(
                                imageVector = action.icon,
                                contentDescription = action.contentDescription,
                                modifier = Modifier.size(iconSize),
                            )
                        }
                    }
                },
                menuContent = {
                    // The menu draws an app surface, so take the accent from the app theme.
                    PlayerControlColors {
                        val isChecked = action.checked == true
                        val activeColor = MaterialTheme.colorScheme.primary
                        val defaultColor = MaterialTheme.colorScheme.onSurface
                        DropdownMenuItem(
                            modifier =
                                Modifier
                                    .widthIn(min = 180.dp)
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                            leadingIcon = {
                                Icon(
                                    action.icon,
                                    contentDescription = null,
                                    tint =
                                        if (isChecked) {
                                            activeColor
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                )
                            },
                            text = {
                                Text(
                                    action.contentDescription,
                                    color = if (isChecked) activeColor else defaultColor,
                                    fontWeight =
                                        if (isChecked) {
                                            FontWeight.SemiBold
                                        } else {
                                            FontWeight.Normal
                                        },
                                )
                            },
                            trailingIcon =
                                if (isChecked || action.trailingText != null) {
                                    @Composable {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            if (action.trailingText != null) {
                                                Text(
                                                    action.trailingText,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = activeColor,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                            if (isChecked) {
                                                Icon(
                                                    MetrolistIcons.Default.Check,
                                                    contentDescription = stringResource(Res.string.active),
                                                    tint = activeColor,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    null
                                },
                            onClick = { action.onClick() },
                            enabled = action.enabled,
                        )
                    }
                },
            )
        }
    }
}
