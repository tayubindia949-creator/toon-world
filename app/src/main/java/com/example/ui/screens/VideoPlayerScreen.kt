package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.util.TypedValue
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ClosedCaptionDisabled
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import com.example.data.local.UserSettings
import com.example.i18n.LocalToonStrings
import com.example.model.AppLanguage
import com.example.model.ContentStatus
import com.example.model.Episode
import com.example.model.Series
import com.example.player.LanguageTrackAvailability
import com.example.player.ToonVideoPlayerController
import com.example.ui.components.ContentStatusBadge
import com.example.ui.components.ToonArtworkImage
import com.example.ui.components.toonFocusableCard
import com.example.ui.theme.CoralSpark
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.EmeraldPublished
import com.example.ui.theme.EnchantedGold
import com.example.ui.theme.GlassOverlay
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

private enum class ActiveTrackSheet {
    NONE,
    AUDIO,
    SUBTITLES
}

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    series: Series?,
    episode: Episode?,
    nextEpisode: Episode?,
    initialPositionMs: Long,
    settings: UserSettings,
    wifiBlocked: Boolean,
    onSaveProgress: (positionMs: Long, durationMs: Long, audioCode: String?, subtitleCode: String?) -> Unit,
    onConfigureStream: (
        episodeId: String,
        streamUrl: String?,
        englishAudioUrl: String?,
        hindiAudioUrl: String?,
        arabicAudioUrl: String?,
        englishSubUrl: String?,
        hindiSubUrl: String?,
        arabicSubUrl: String?
    ) -> Unit,
    onSelectNextEpisode: (Episode) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(context) { context.findActivity() }
    val strings = LocalToonStrings.current
    val appLang = strings.language

    if (series == null || episode == null) {
        Box(modifier = modifier.fillMaxSize().background(ObsidianCanvas), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(strings.episodeUnavailable, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Button(onClick = onBack) { Text(strings.backLabel) }
            }
        }
        return
    }

    val controller = remember(context) { ToonVideoPlayerController(context) }
    val playbackState by controller.state.collectAsStateWithLifecycle()

    var controlsVisible by remember { mutableStateOf(true) }
    var isFullscreen by rememberSaveable { mutableStateOf(false) }
    var activeSheet by remember { mutableStateOf(ActiveTrackSheet.NONE) }
    var showConfigureDialog by remember { mutableStateOf(false) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPositionMs by remember { mutableFloatStateOf(0f) }

    // Manage fullscreen immersive mode and orientation safely
    DisposableEffect(isFullscreen, activity) {
        if (activity != null) {
            val window = activity.window
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (isFullscreen) {
                insetsController.hide(WindowInsetsCompat.Type.systemBars())
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                insetsController.show(WindowInsetsCompat.Type.systemBars())
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
        onDispose {
            if (activity != null) {
                val insetsController = WindowCompat.getInsetsController(activity.window, view)
                insetsController.show(WindowInsetsCompat.Type.systemBars())
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    // Load episode whenever episode or configured media signature changes
    val mediaSignature = remember(episode) {
        val a = episode.mediaSource.audioTracks.joinToString(",") { "${it.languageCode}:${it.audioUrl.orEmpty()}" }
        val s = episode.mediaSource.subtitleTracks.joinToString(",") { "${it.languageCode}:${it.subtitleUrl.orEmpty()}" }
        "${episode.id}|${episode.mediaSource.streamUrl.orEmpty()}|$a|$s"
    }

    LaunchedEffect(mediaSignature, wifiBlocked) {
        val preferredSub = if (settings.subtitlesEnabled) settings.preferredSubtitleLanguage else null
        controller.loadEpisode(
            episode = episode,
            initialPositionMs = initialPositionMs,
            preferredAudioCode = settings.preferredAudioLanguage,
            preferredSubtitleCode = preferredSub,
            offlineFriendlyMode = settings.offlineFriendlyMode,
            wifiOnlyBlocked = wifiBlocked
        )
    }

    // Tick position every 1s & persist progress every 5s
    LaunchedEffect(episode.id) {
        var tickCount = 0
        while (true) {
            delay(1000L)
            controller.tickPreviewPosition()
            tickCount++
            if (tickCount % 5 == 0) {
                val st = controller.state.value
                if (st.currentPositionMs > 0L) {
                    onSaveProgress(
                        st.currentPositionMs,
                        st.durationMs,
                        st.selectedAudioCode,
                        st.selectedSubtitleCode
                    )
                }
            }
        }
    }

    // Auto-play next episode if enabled
    LaunchedEffect(playbackState.hasEnded, nextEpisode?.id, settings.autoPlayNextEpisode) {
        if (playbackState.hasEnded && settings.autoPlayNextEpisode && nextEpisode != null) {
            onSelectNextEpisode(nextEpisode)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            val st = controller.state.value
            onSaveProgress(
                st.currentPositionMs,
                st.durationMs,
                st.selectedAudioCode,
                st.selectedSubtitleCode
            )
            controller.release()
        }
    }

    BackHandler {
        when {
            activeSheet != ActiveTrackSheet.NONE -> activeSheet = ActiveTrackSheet.NONE
            isFullscreen -> isFullscreen = false
            else -> onBack()
        }
    }

    val localizedSeriesTitle = series.localizedTitle(appLang)
    val localizedEpisodeTitle = episode.localizedTitle(appLang)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("video_player_screen")
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    when (keyEvent.key) {
                        Key.DirectionCenter, Key.Enter, Key.Spacebar -> {
                            if (activeSheet == ActiveTrackSheet.NONE && !controlsVisible) {
                                controlsVisible = true
                                controller.togglePlayPause()
                                true
                            } else {
                                false
                            }
                        }
                        Key.DirectionLeft -> {
                            if (activeSheet == ActiveTrackSheet.NONE && !controlsVisible) {
                                controlsVisible = true
                                controller.seekBy(-10_000L)
                                true
                            } else {
                                false
                            }
                        }
                        Key.DirectionRight -> {
                            if (activeSheet == ActiveTrackSheet.NONE && !controlsVisible) {
                                controlsVisible = true
                                controller.seekBy(10_000L)
                                true
                            } else {
                                false
                            }
                        }
                        Key.DirectionUp, Key.DirectionDown -> {
                            if (!controlsVisible) {
                                controlsVisible = true
                                true
                            } else {
                                false
                            }
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (activeSheet == ActiveTrackSheet.NONE) {
                    controlsVisible = !controlsVisible
                } else {
                    activeSheet = ActiveTrackSheet.NONE
                }
            }
    ) {
        // Real Media3 PlayerView when stream is configured; honest unconfigured state otherwise
        if (playbackState.isLiveStreamConfigured) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        keepScreenOn = true
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        subtitleView?.setFixedTextSize(
                            TypedValue.COMPLEX_UNIT_SP,
                            18f * settings.subtitleTextScale
                        )
                        player = controller.exoPlayer
                    }
                },
                update = { playerView ->
                    if (playerView.player !== controller.exoPlayer) {
                        playerView.player = controller.exoPlayer
                    }
                    playerView.subtitleView?.setFixedTextSize(
                        TypedValue.COMPLEX_UNIT_SP,
                        18f * settings.subtitleTextScale
                    )
                }
            )
        } else {
            ToonArtworkImage(
                artworkKey = episode.artworkKey,
                thumbnailUrl = episode.thumbnailUrl ?: series.thumbnailUrl,
                contentDescription = localizedEpisodeTitle,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianCanvas.copy(alpha = 0.58f))
            )

            // Honest notice when no video/audio stream is attached yet (never fakes playback)
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ContentStatusBadge(status = ContentStatus.DEMO)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = GlassOverlay,
                    border = BorderStroke(1.dp, OutlineSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${strings.noLiveStreamConfiguredTitle} • $localizedEpisodeTitle",
                            style = MaterialTheme.typography.titleMedium,
                            color = EnchantedGold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = strings.noLiveStreamConfiguredBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        OutlinedButton(
                            onClick = { showConfigureDialog = true },
                            border = BorderStroke(1.dp, LuminousCyan),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = LuminousCyan),
                            modifier = Modifier.testTag("player_configure_source_button")
                        ) {
                            Icon(Icons.Filled.AddLink, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.attachVideoSourceBtn)
                        }
                    }
                }
            }
        }

        if (playbackState.isBuffering) {
            CircularProgressIndicator(
                color = LuminousCyan,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        if (playbackState.errorMessage != null) {
            val displayError = if (playbackState.errorMessage == "WIFI_ONLY_BLOCKED") {
                strings.wifiBlockedMessage
            } else {
                "${strings.playbackErrorPrefix}: ${playbackState.errorMessage}"
            }
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                shape = RoundedCornerShape(16.dp),
                color = MidnightSurface,
                border = BorderStroke(1.dp, CoralSpark)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = displayError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = {
                            val sub = if (settings.subtitlesEnabled) settings.preferredSubtitleLanguage else null
                            controller.loadEpisode(
                                episode = episode,
                                initialPositionMs = playbackState.currentPositionMs,
                                preferredAudioCode = playbackState.selectedAudioCode ?: settings.preferredAudioLanguage,
                                preferredSubtitleCode = sub,
                                offlineFriendlyMode = settings.offlineFriendlyMode,
                                wifiOnlyBlocked = wifiBlocked
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LuminousCyan, contentColor = ObsidianCanvas)
                    ) {
                        Text(strings.retryPlayback)
                    }
                }
            }
        }

        // Controls Overlay
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                ObsidianCanvas.copy(alpha = 0.86f),
                                Color.Transparent,
                                ObsidianCanvas.copy(alpha = 0.94f)
                            )
                        )
                    )
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(GlassOverlay)
                                .testTag("player_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.backLabel,
                                tint = TextPrimary
                            )
                        }
                        Column {
                            Text(
                                text = localizedSeriesTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = LuminousCyan
                            )
                            Text(
                                text = "S${episode.seasonNumber} E${episode.episodeNumber} • $localizedEpisodeTitle",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(
                            onClick = { showConfigureDialog = true },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(GlassOverlay)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddLink,
                                contentDescription = strings.attachVideoSourceBtn,
                                tint = EnchantedGold
                            )
                        }
                        IconButton(
                            onClick = { isFullscreen = !isFullscreen },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(GlassOverlay)
                                .testTag("player_fullscreen_button")
                        ) {
                            Icon(
                                imageVector = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                contentDescription = if (isFullscreen) strings.fullscreenExitDesc else strings.fullscreenEnterDesc,
                                tint = TextPrimary
                            )
                        }
                    }
                }

                // Center Transport Controls (shown when stream is configured)
                if (playbackState.isLiveStreamConfigured) {
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TransportCircleButton(
                            icon = Icons.Filled.Replay10,
                            contentDescription = strings.rewind10Desc,
                            onClick = { controller.seekBy(-10_000L) },
                            tag = "player_rewind_button"
                        )
                        TransportCircleButton(
                            icon = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) strings.pauseContentDesc else strings.playContentDesc,
                            sizeDp = 68,
                            isPrimary = true,
                            onClick = { controller.togglePlayPause() },
                            tag = "player_play_pause_button"
                        )
                        TransportCircleButton(
                            icon = Icons.Filled.Forward10,
                            contentDescription = strings.forward10Desc,
                            onClick = { controller.seekBy(10_000L) },
                            tag = "player_forward_button"
                        )
                    }
                }

                // Bottom Bar: Seekbar + Audio/Subtitle Track Selectors
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val durationMs = playbackState.durationMs.coerceAtLeast(1L)
                    val displayPositionMs = if (isScrubbing) scrubPositionMs.toLong() else playbackState.currentPositionMs

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = formatDurationMs(displayPositionMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                        Slider(
                            value = displayPositionMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                            onValueChange = {
                                if (playbackState.isLiveStreamConfigured) {
                                    isScrubbing = true
                                    scrubPositionMs = it
                                }
                            },
                            onValueChangeFinished = {
                                if (playbackState.isLiveStreamConfigured) {
                                    isScrubbing = false
                                    controller.seekTo(scrubPositionMs.toLong())
                                }
                            },
                            enabled = playbackState.isLiveStreamConfigured,
                            valueRange = 0f..durationMs.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = LuminousCyan,
                                activeTrackColor = LuminousCyan,
                                inactiveTrackColor = OutlineSubtle
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("player_seek_slider")
                        )
                        Text(
                            text = formatDurationMs(durationMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val activeAudioLang = playbackState.selectedAudioCode?.let { AppLanguage.fromCode(it) }
                            val audioBtnLabel = activeAudioLang?.nativeName ?: strings.unavailableLabel
                            PlayerTrackChip(
                                icon = Icons.Filled.GraphicEq,
                                label = "${strings.audioButtonPrefix}: $audioBtnLabel",
                                onClick = { activeSheet = ActiveTrackSheet.AUDIO },
                                tag = "player_audio_selector_button"
                            )

                            val activeSubLang = playbackState.selectedSubtitleCode?.let { AppLanguage.fromCode(it) }
                            val subBtnLabel = activeSubLang?.nativeName ?: strings.offWord
                            PlayerTrackChip(
                                icon = if (activeSubLang != null) Icons.Filled.ClosedCaption else Icons.Filled.ClosedCaptionDisabled,
                                label = "${strings.subsButtonPrefix}: $subBtnLabel",
                                onClick = { activeSheet = ActiveTrackSheet.SUBTITLES },
                                tag = "player_subtitle_selector_button"
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f)
                            PlayerTrackChip(
                                icon = Icons.Filled.Speed,
                                label = "${playbackState.playbackSpeed}x",
                                onClick = {
                                    val idx = speeds.indexOf(playbackState.playbackSpeed)
                                    controller.setPlaybackSpeed(speeds[(idx + 1) % speeds.size])
                                },
                                tag = "player_speed_button"
                            )

                            if (nextEpisode != null) {
                                PlayerTrackChip(
                                    icon = Icons.Filled.SkipNext,
                                    label = strings.nextEpButton,
                                    onClick = { onSelectNextEpisode(nextEpisode) },
                                    tag = "player_next_episode_button"
                                )
                            }
                        }
                    }
                }
            }
        }

        // In-Player Audio / Subtitle Language Selector Sheet (English, Hindi, Arabic + Honest Availability)
        if (activeSheet != ActiveTrackSheet.NONE) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianCanvas.copy(alpha = 0.72f))
                    .clickable { activeSheet = ActiveTrackSheet.NONE },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MidnightSurface,
                    border = BorderStroke(1.dp, OutlineSubtle),
                    modifier = Modifier
                        .widthIn(max = 480.dp)
                        .fillMaxWidth(0.9f)
                        .padding(16.dp)
                        .clickable(enabled = false) {}
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (activeSheet == ActiveTrackSheet.AUDIO) {
                                    strings.selectAudioLanguageTitle
                                } else {
                                    strings.selectSubtitleLanguageTitle
                                },
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                            IconButton(onClick = { activeSheet = ActiveTrackSheet.NONE }) {
                                Icon(Icons.Filled.Close, contentDescription = strings.cancelLabel, tint = TextSecondary)
                            }
                        }

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            if (activeSheet == ActiveTrackSheet.AUDIO) {
                                items(playbackState.audioAvailability, key = { it.language.code }) { track ->
                                    val selected = track.isAvailable &&
                                        track.language.code.equals(playbackState.selectedAudioCode, ignoreCase = true)
                                    TrackAvailabilityRow(
                                        track = track,
                                        selected = selected,
                                        availableDetail = if (track.hasExternalUrl) strings.externalTrackLabel else strings.embeddedInStreamLabel,
                                        unavailableDetail = strings.noAudioTrackLabel,
                                        onClick = {
                                            if (track.isAvailable) {
                                                // In-place track switch: keeps exact current playback position
                                                controller.applyTrackPreferences(
                                                    audioLanguageCode = track.language.code,
                                                    subtitleLanguageCode = playbackState.selectedSubtitleCode,
                                                    offlineFriendlyMode = settings.offlineFriendlyMode
                                                )
                                                activeSheet = ActiveTrackSheet.NONE
                                            }
                                        },
                                        tag = "audio_option_${track.language.code}"
                                    )
                                }
                            } else {
                                item {
                                    SubtitleOffRow(
                                        selected = playbackState.selectedSubtitleCode == null,
                                        onClick = {
                                            controller.applyTrackPreferences(
                                                audioLanguageCode = playbackState.selectedAudioCode,
                                                subtitleLanguageCode = null,
                                                offlineFriendlyMode = settings.offlineFriendlyMode
                                            )
                                            activeSheet = ActiveTrackSheet.NONE
                                        }
                                    )
                                }
                                items(playbackState.subtitleAvailability, key = { it.language.code }) { track ->
                                    val selected = track.isAvailable &&
                                        track.language.code.equals(playbackState.selectedSubtitleCode, ignoreCase = true)
                                    TrackAvailabilityRow(
                                        track = track,
                                        selected = selected,
                                        availableDetail = if (track.hasExternalUrl) strings.externalTrackLabel else strings.embeddedInStreamLabel,
                                        unavailableDetail = strings.noSubtitleFileLabel,
                                        onClick = {
                                            if (track.isAvailable) {
                                                controller.applyTrackPreferences(
                                                    audioLanguageCode = playbackState.selectedAudioCode,
                                                    subtitleLanguageCode = track.language.code,
                                                    offlineFriendlyMode = settings.offlineFriendlyMode
                                                )
                                                activeSheet = ActiveTrackSheet.NONE
                                            }
                                        },
                                        tag = "subtitle_option_${track.language.code}"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showConfigureDialog) {
        ConfigureEpisodeStreamDialog(
            episode = episode,
            onDismiss = { showConfigureDialog = false },
            onSave = { streamUrl, enAud, hiAud, arAud, enSub, hiSub, arSub ->
                onConfigureStream(episode.id, streamUrl, enAud, hiAud, arAud, enSub, hiSub, arSub)
                showConfigureDialog = false
            }
        )
    }
}

@Composable
private fun TrackAvailabilityRow(
    track: LanguageTrackAvailability,
    selected: Boolean,
    availableDetail: String,
    unavailableDetail: String,
    onClick: () -> Unit,
    tag: String
) {
    val strings = LocalToonStrings.current
    val bgColor = when {
        selected -> LuminousCyan.copy(alpha = 0.16f)
        track.isAvailable -> ElevatedSlate
        else -> ElevatedSlate.copy(alpha = 0.45f)
    }
    val borderColor = when {
        selected -> LuminousCyan
        else -> OutlineSubtle
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
            .then(
                if (track.isAvailable) {
                    Modifier.toonFocusableCard(
                        shape = RoundedCornerShape(14.dp),
                        defaultBorderColor = borderColor,
                        onClick = onClick
                    )
                } else {
                    Modifier.clip(RoundedCornerShape(14.dp))
                }
            )
            .background(bgColor)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.languageDisplayName(track.language),
                    style = MaterialTheme.typography.titleMedium,
                    color = when {
                        selected -> LuminousCyan
                        track.isAvailable -> TextPrimary
                        else -> TextMuted
                    }
                )
                Text(
                    text = if (track.isAvailable) availableDetail else unavailableDetail,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (track.isAvailable) TextSecondary else TextMuted
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (selected) {
                Icon(Icons.Filled.Check, contentDescription = strings.availableLabel, tint = LuminousCyan)
            } else if (!track.isAvailable) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ObsidianCanvas.copy(alpha = 0.7f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = TextMuted, modifier = Modifier.size(12.dp))
                        Text(
                            text = strings.unavailableLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            } else {
                Text(
                    text = strings.availableLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldPublished
                )
            }
        }
    }
}

@Composable
private fun SubtitleOffRow(
    selected: Boolean,
    onClick: () -> Unit
) {
    val strings = LocalToonStrings.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("subtitle_option_off")
            .toonFocusableCard(
                shape = RoundedCornerShape(14.dp),
                defaultBorderColor = if (selected) LuminousCyan else OutlineSubtle,
                onClick = onClick
            )
            .background(if (selected) LuminousCyan.copy(alpha = 0.16f) else ElevatedSlate)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.subtitlesOffTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (selected) LuminousCyan else TextPrimary
                )
                Text(
                    text = strings.subtitlesOffDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            if (selected) {
                Icon(Icons.Filled.Check, contentDescription = strings.offWord, tint = LuminousCyan)
            }
        }
    }
}

@Composable
private fun TransportCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tag: String,
    sizeDp: Int = 52,
    isPrimary: Boolean = false
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .testTag(tag)
            .toonFocusableCard(
                shape = CircleShape,
                defaultBorderColor = if (isPrimary) LuminousCyan else OutlineSubtle,
                onClick = onClick
            )
            .background(if (isPrimary) LuminousCyan else GlassOverlay),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isPrimary) ObsidianCanvas else TextPrimary,
            modifier = Modifier.size((sizeDp * 0.55f).dp)
        )
    }
}

@Composable
private fun PlayerTrackChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    tag: String
) {
    Box(
        modifier = Modifier
            .testTag(tag)
            .toonFocusableCard(
                shape = RoundedCornerShape(12.dp),
                onClick = onClick
            )
            .background(GlassOverlay)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = LuminousCyan, modifier = Modifier.size(18.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ConfigureEpisodeStreamDialog(
    episode: Episode,
    onDismiss: () -> Unit,
    onSave: (
        streamUrl: String?,
        englishAudioUrl: String?,
        hindiAudioUrl: String?,
        arabicAudioUrl: String?,
        englishSubUrl: String?,
        hindiSubUrl: String?,
        arabicSubUrl: String?
    ) -> Unit
) {
    val strings = LocalToonStrings.current
    var streamUrl by remember { mutableStateOf(episode.mediaSource.streamUrl.orEmpty()) }
    var enAudio by remember { mutableStateOf(episode.mediaSource.audioTracks.firstOrNull { it.languageCode == "en" }?.audioUrl.orEmpty()) }
    var hiAudio by remember { mutableStateOf(episode.mediaSource.audioTracks.firstOrNull { it.languageCode == "hi" }?.audioUrl.orEmpty()) }
    var arAudio by remember { mutableStateOf(episode.mediaSource.audioTracks.firstOrNull { it.languageCode == "ar" }?.audioUrl.orEmpty()) }
    var enSub by remember { mutableStateOf(episode.mediaSource.subtitleTracks.firstOrNull { it.languageCode == "en" }?.subtitleUrl.orEmpty()) }
    var hiSub by remember { mutableStateOf(episode.mediaSource.subtitleTracks.firstOrNull { it.languageCode == "hi" }?.subtitleUrl.orEmpty()) }
    var arSub by remember { mutableStateOf(episode.mediaSource.subtitleTracks.firstOrNull { it.languageCode == "ar" }?.subtitleUrl.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text(strings.configureVideoDialogTitle) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(strings.configureVideoDialogDesc, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = streamUrl,
                    onValueChange = { streamUrl = it },
                    label = { Text(strings.videoStreamUrlLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = enAudio, onValueChange = { enAudio = it }, label = { Text("English ${strings.audioTrackUrlHint}") }, singleLine = true)
                OutlinedTextField(value = hiAudio, onValueChange = { hiAudio = it }, label = { Text("हिन्दी ${strings.audioTrackUrlHint}") }, singleLine = true)
                OutlinedTextField(value = arAudio, onValueChange = { arAudio = it }, label = { Text("العربية ${strings.audioTrackUrlHint}") }, singleLine = true)
                OutlinedTextField(value = enSub, onValueChange = { enSub = it }, label = { Text("English ${strings.subtitleTrackUrlHint}") }, singleLine = true)
                OutlinedTextField(value = hiSub, onValueChange = { hiSub = it }, label = { Text("हिन्दी ${strings.subtitleTrackUrlHint}") }, singleLine = true)
                OutlinedTextField(value = arSub, onValueChange = { arSub = it }, label = { Text("العربية ${strings.subtitleTrackUrlHint}") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        streamUrl.takeIf { it.isNotBlank() },
                        enAudio.takeIf { it.isNotBlank() },
                        hiAudio.takeIf { it.isNotBlank() },
                        arAudio.takeIf { it.isNotBlank() },
                        enSub.takeIf { it.isNotBlank() },
                        hiSub.takeIf { it.isNotBlank() },
                        arSub.takeIf { it.isNotBlank() }
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = LuminousCyan, contentColor = ObsidianCanvas)
            ) {
                Text(strings.saveAndApply, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelLabel, color = TextSecondary)
            }
        }
    )
}

private fun formatDurationMs(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%02d:%02d".format(minutes, seconds)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
