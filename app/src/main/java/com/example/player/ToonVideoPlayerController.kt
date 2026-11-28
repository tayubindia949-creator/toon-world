package com.example.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.SingleSampleMediaSource
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.example.model.AppLanguage
import com.example.model.AudioTrackConfig
import com.example.model.Episode
import com.example.model.SubtitleTrackConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class LanguageTrackAvailability(
    val language: AppLanguage,
    val isAvailable: Boolean,
    val isEmbedded: Boolean = false,
    val hasExternalUrl: Boolean = false
)

data class PlayerPlaybackState(
    val isLiveStreamConfigured: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val hasEnded: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val selectedAudioCode: String? = null,
    val selectedSubtitleCode: String? = null,
    val errorMessage: String? = null,
    val audioAvailability: List<LanguageTrackAvailability> = AppLanguage.entries.map {
        LanguageTrackAvailability(it, isAvailable = false)
    },
    val subtitleAvailability: List<LanguageTrackAvailability> = AppLanguage.entries.map {
        LanguageTrackAvailability(it, isAvailable = false)
    }
)

@OptIn(UnstableApi::class)
class ToonVideoPlayerController(context: Context) {

    private val appContext = context.applicationContext
    private val trackSelector = DefaultTrackSelector(appContext)
    val exoPlayer: ExoPlayer = ExoPlayer.Builder(appContext)
        .setTrackSelector(trackSelector)
        .build()

    private val _state = MutableStateFlow(PlayerPlaybackState())
    val state: StateFlow<PlayerPlaybackState> = _state.asStateFlow()

    private var currentEpisode: Episode? = null
    private var loadedMediaSignature: String? = null

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _state.update {
                it.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING,
                    hasEnded = playbackState == Player.STATE_ENDED,
                    durationMs = exoPlayer.duration.takeIf { d -> d > 0 } ?: it.durationMs
                )
            }
        }

        override fun onTracksChanged(tracks: Tracks) {
            val embeddedAudioCodes = mutableSetOf<String>()
            val embeddedTextCodes = mutableSetOf<String>()
            var activeAudio: String? = null
            var activeSub: String? = null

            for (group in tracks.groups) {
                if (group.type == C.TRACK_TYPE_AUDIO) {
                    for (i in 0 until group.length) {
                        val lang = normalizeLanguageCode(group.getTrackFormat(i).language)
                        if (lang != null) {
                            embeddedAudioCodes.add(lang)
                            if (group.isTrackSelected(i)) {
                                activeAudio = lang
                            }
                        }
                    }
                } else if (group.type == C.TRACK_TYPE_TEXT) {
                    for (i in 0 until group.length) {
                        val lang = normalizeLanguageCode(group.getTrackFormat(i).language)
                        if (lang != null) {
                            embeddedTextCodes.add(lang)
                            if (group.isTrackSelected(i)) {
                                activeSub = lang
                            }
                        }
                    }
                }
            }

            val ep = currentEpisode
            val updatedAudioAvail = computeAudioAvailability(ep, embeddedAudioCodes)
            val updatedSubAvail = computeSubtitleAvailability(ep, embeddedTextCodes)

            _state.update { current ->
                current.copy(
                    audioAvailability = updatedAudioAvail,
                    subtitleAvailability = updatedSubAvail,
                    selectedAudioCode = activeAudio ?: current.selectedAudioCode,
                    selectedSubtitleCode = if (exoPlayer.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)) {
                        null
                    } else {
                        activeSub ?: current.selectedSubtitleCode
                    }
                )
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "${error.errorCodeName}: ${error.localizedMessage ?: "Unable to stream media source"}"
                )
            }
        }
    }

    init {
        exoPlayer.addListener(playerListener)
    }

    fun loadEpisode(
        episode: Episode,
        initialPositionMs: Long,
        preferredAudioCode: String,
        preferredSubtitleCode: String?,
        offlineFriendlyMode: Boolean,
        wifiOnlyBlocked: Boolean
    ) {
        val streamUrl = episode.mediaSource.streamUrl?.trim()?.takeIf { it.isNotBlank() }
        val signature = buildMediaSignature(episode)

        // If the exact same episode & media sources are already loaded, do not restart playback
        if (signature == loadedMediaSignature && currentEpisode?.id == episode.id && !wifiOnlyBlocked) {
            currentEpisode = episode
            return
        }

        val previousPosition = if (currentEpisode?.id == episode.id && exoPlayer.currentPosition > 0L) {
            exoPlayer.currentPosition
        } else {
            initialPositionMs
        }

        currentEpisode = episode
        loadedMediaSignature = signature

        val initialAudioAvail = computeAudioAvailability(episode, emptySet())
        val initialSubAvail = computeSubtitleAvailability(episode, emptySet())

        val resolvedAudio = initialAudioAvail
            .firstOrNull { it.isAvailable && it.language.code.equals(preferredAudioCode, ignoreCase = true) }
            ?.language?.code
            ?: initialAudioAvail.firstOrNull { it.isAvailable }?.language?.code

        val resolvedSub = if (preferredSubtitleCode == null) {
            null
        } else {
            initialSubAvail
                .firstOrNull { it.isAvailable && it.language.code.equals(preferredSubtitleCode, ignoreCase = true) }
                ?.language?.code
        }

        if (streamUrl == null) {
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
            val demoDurationMs = episode.durationMinutes.coerceAtLeast(1) * 60_000L
            _state.value = PlayerPlaybackState(
                isLiveStreamConfigured = false,
                isPlaying = false,
                isBuffering = false,
                currentPositionMs = previousPosition.coerceIn(0L, demoDurationMs),
                durationMs = demoDurationMs,
                selectedAudioCode = resolvedAudio,
                selectedSubtitleCode = resolvedSub,
                errorMessage = null,
                audioAvailability = initialAudioAvail,
                subtitleAvailability = initialSubAvail
            )
            return
        }

        if (wifiOnlyBlocked) {
            exoPlayer.stop()
            _state.value = PlayerPlaybackState(
                isLiveStreamConfigured = true,
                isPlaying = false,
                selectedAudioCode = resolvedAudio,
                selectedSubtitleCode = resolvedSub,
                errorMessage = "WIFI_ONLY_BLOCKED",
                audioAvailability = initialAudioAvail,
                subtitleAvailability = initialSubAvail
            )
            return
        }

        val subtitleConfigs = episode.mediaSource.subtitleTracks
            .filter { !it.subtitleUrl.isNullOrBlank() }
            .map { sub -> buildSubtitleConfig(sub) }

        val mediaItem = MediaItem.Builder()
            .setUri(Uri.parse(streamUrl))
            .setSubtitleConfigurations(subtitleConfigs)
            .build()

        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
        val baseFactory = DefaultMediaSourceFactory(appContext)
            .setDataSourceFactory(httpFactory)

        val primarySource = baseFactory.createMediaSource(mediaItem)

        // Merge any sidecar audio track URLs into the single MediaSource upfront so switching
        // between English, Hindi, and Arabic never restarts the episode or resets playback position.
        val externalAudioSources = episode.mediaSource.audioTracks
            .filter { !it.audioUrl.isNullOrBlank() }
            .map { audio -> buildSidecarAudioSource(audio, httpFactory) }

        val finalSource: MediaSource = if (externalAudioSources.isEmpty()) {
            primarySource
        } else {
            MergingMediaSource(primarySource, *externalAudioSources.toTypedArray())
        }

        applyTrackPreferences(
            audioLanguageCode = resolvedAudio ?: preferredAudioCode,
            subtitleLanguageCode = resolvedSub,
            offlineFriendlyMode = offlineFriendlyMode
        )

        _state.value = PlayerPlaybackState(
            isLiveStreamConfigured = true,
            isPlaying = true,
            isBuffering = true,
            currentPositionMs = previousPosition,
            durationMs = episode.durationMinutes.coerceAtLeast(1) * 60_000L,
            selectedAudioCode = resolvedAudio ?: preferredAudioCode,
            selectedSubtitleCode = resolvedSub,
            errorMessage = null,
            audioAvailability = initialAudioAvail,
            subtitleAvailability = initialSubAvail
        )

        exoPlayer.setMediaSource(finalSource)
        if (previousPosition > 0L) {
            exoPlayer.seekTo(previousPosition)
        }
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    private fun computeAudioAvailability(
        episode: Episode?,
        embeddedCodes: Set<String>
    ): List<LanguageTrackAvailability> {
        val hasStream = episode?.mediaSource?.hasConfiguredStream == true
        val configuredTracks = episode?.mediaSource?.audioTracks.orEmpty()

        return AppLanguage.entries.map { lang ->
            val matchingConfig = configuredTracks.firstOrNull {
                normalizeLanguageCode(it.languageCode) == lang.code
            }
            val hasExternalUrl = !matchingConfig?.audioUrl.isNullOrBlank()
            val isEmbedded = hasStream && (
                lang.code in embeddedCodes ||
                    (matchingConfig?.isEmbeddedInStream == true)
                )
            LanguageTrackAvailability(
                language = lang,
                isAvailable = hasExternalUrl || isEmbedded,
                isEmbedded = isEmbedded,
                hasExternalUrl = hasExternalUrl
            )
        }
    }

    private fun computeSubtitleAvailability(
        episode: Episode?,
        embeddedCodes: Set<String>
    ): List<LanguageTrackAvailability> {
        val hasStream = episode?.mediaSource?.hasConfiguredStream == true
        val configuredTracks = episode?.mediaSource?.subtitleTracks.orEmpty()

        return AppLanguage.entries.map { lang ->
            val matchingConfig = configuredTracks.firstOrNull {
                normalizeLanguageCode(it.languageCode) == lang.code
            }
            val hasExternalUrl = !matchingConfig?.subtitleUrl.isNullOrBlank()
            val isEmbedded = hasStream && (
                lang.code in embeddedCodes ||
                    (matchingConfig?.isEmbeddedInStream == true)
                )
            LanguageTrackAvailability(
                language = lang,
                isAvailable = hasExternalUrl || isEmbedded,
                isEmbedded = isEmbedded,
                hasExternalUrl = hasExternalUrl
            )
        }
    }

    private fun buildMediaSignature(episode: Episode): String {
        val audioSig = episode.mediaSource.audioTracks.joinToString(",") { "${it.languageCode}:${it.audioUrl.orEmpty()}" }
        val subSig = episode.mediaSource.subtitleTracks.joinToString(",") { "${it.languageCode}:${it.subtitleUrl.orEmpty()}" }
        return "${episode.id}|${episode.mediaSource.streamUrl.orEmpty()}|$audioSig|$subSig"
    }

    private fun buildSubtitleConfig(sub: SubtitleTrackConfig): MediaItem.SubtitleConfiguration {
        val mime = when {
            sub.subtitleUrl?.endsWith(".srt", ignoreCase = true) == true -> MimeTypes.APPLICATION_SUBRIP
            sub.subtitleUrl?.endsWith(".ttml", ignoreCase = true) == true -> MimeTypes.APPLICATION_TTML
            else -> sub.mimeType.ifBlank { MimeTypes.TEXT_VTT }
        }
        return MediaItem.SubtitleConfiguration.Builder(Uri.parse(sub.subtitleUrl!!))
            .setId(sub.id)
            .setMimeType(mime)
            .setLanguage(sub.languageCode)
            .setLabel("${sub.displayName} (${sub.nativeName})")
            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
            .build()
    }

    private fun buildSidecarAudioSource(
        audio: AudioTrackConfig,
        httpFactory: DefaultHttpDataSource.Factory
    ): MediaSource {
        val url = audio.audioUrl!!
        val mime = when {
            url.endsWith(".mp3", ignoreCase = true) -> MimeTypes.AUDIO_MPEG
            url.endsWith(".opus", ignoreCase = true) -> MimeTypes.AUDIO_OPUS
            else -> MimeTypes.AUDIO_AAC
        }
        val mediaItem = MediaItem.Builder()
            .setUri(Uri.parse(url))
            .setMimeType(mime)
            .setMediaId(audio.id)
            .build()
        return DefaultMediaSourceFactory(appContext)
            .setDataSourceFactory(httpFactory)
            .createMediaSource(mediaItem)
            .also {
                // Tag preference hint if needed via TrackSelectionParameters
                @Suppress("UNUSED_EXPRESSION")
                Format.Builder().setLanguage(audio.languageCode).setLabel(audio.displayName).build()
            }
    }

    /**
     * Switches audio and/or subtitle tracks in-place using TrackSelectionParameters & TrackSelectionOverride
     * without calling prepare() or resetting the current playback position.
     */
    fun applyTrackPreferences(
        audioLanguageCode: String?,
        subtitleLanguageCode: String?,
        offlineFriendlyMode: Boolean = false
    ) {
        val builder = exoPlayer.trackSelectionParameters.buildUpon()
            .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)

        if (!audioLanguageCode.isNullOrBlank()) {
            builder.setPreferredAudioLanguage(audioLanguageCode)
        }

        if (subtitleLanguageCode == null) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
        } else {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .setPreferredTextLanguage(subtitleLanguageCode)
        }

        if (offlineFriendlyMode) {
            builder.setMaxVideoSizeSd()
        } else {
            builder.clearVideoSizeConstraints()
        }

        if (_state.value.isLiveStreamConfigured) {
            for (group in exoPlayer.currentTracks.groups) {
                if (group.type == C.TRACK_TYPE_AUDIO && !audioLanguageCode.isNullOrBlank()) {
                    for (i in 0 until group.length) {
                        val lang = normalizeLanguageCode(group.getTrackFormat(i).language)
                        if (lang != null && lang.equals(audioLanguageCode, ignoreCase = true)) {
                            builder.setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, i))
                            break
                        }
                    }
                } else if (group.type == C.TRACK_TYPE_TEXT && subtitleLanguageCode != null) {
                    for (i in 0 until group.length) {
                        val lang = normalizeLanguageCode(group.getTrackFormat(i).language)
                        if (lang != null && lang.equals(subtitleLanguageCode, ignoreCase = true)) {
                            builder.setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, i))
                            break
                        }
                    }
                }
            }
        }

        exoPlayer.trackSelectionParameters = builder.build()
        _state.update {
            it.copy(
                selectedAudioCode = audioLanguageCode ?: it.selectedAudioCode,
                selectedSubtitleCode = subtitleLanguageCode
            )
        }
    }

    fun togglePlayPause() {
        if (_state.value.isLiveStreamConfigured) {
            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
        }
    }

    fun seekTo(positionMs: Long) {
        if (!_state.value.isLiveStreamConfigured) return
        val duration = _state.value.durationMs.coerceAtLeast(1L)
        val clamped = positionMs.coerceIn(0L, duration)
        exoPlayer.seekTo(clamped)
        _state.update { it.copy(currentPositionMs = clamped, hasEnded = clamped >= duration) }
    }

    fun seekBy(deltaMs: Long) {
        if (!_state.value.isLiveStreamConfigured) return
        seekTo(exoPlayer.currentPosition + deltaMs)
    }

    fun setPlaybackSpeed(speed: Float) {
        if (_state.value.isLiveStreamConfigured) {
            exoPlayer.playbackParameters = PlaybackParameters(speed)
        }
        _state.update { it.copy(playbackSpeed = speed) }
    }

    fun tickPreviewPosition() {
        if (_state.value.isLiveStreamConfigured) {
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration.takeIf { it > 0 } ?: _state.value.durationMs
            _state.update { it.copy(currentPositionMs = pos, durationMs = dur) }
        }
    }

    fun release() {
        exoPlayer.removeListener(playerListener)
        exoPlayer.release()
    }

    companion object {
        fun normalizeLanguageCode(raw: String?): String? {
            if (raw.isNullOrBlank()) return null
            val primary = raw.trim().lowercase().substringBefore('-').substringBefore('_')
            return when (primary) {
                "eng" -> "en"
                "hin" -> "hi"
                "ara" -> "ar"
                else -> primary
            }
        }
    }
}
