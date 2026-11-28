package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.WatchProgressEntity
import com.example.i18n.LocalToonStrings
import com.example.model.AppLanguage
import com.example.model.Episode
import com.example.model.Series
import com.example.ui.components.CategoryPill
import com.example.ui.components.ContentStatusBadge
import com.example.ui.components.ToonArtworkImage
import com.example.ui.components.ToonLayoutClass
import com.example.ui.components.computeAdaptiveMetrics
import com.example.ui.components.rememberIsTelevision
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

@Composable
fun SeriesDetailScreen(
    series: Series?,
    isFavorite: Boolean,
    watchProgressMap: Map<String, WatchProgressEntity>,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val strings = LocalToonStrings.current
    val appLang = strings.language

    if (series == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(strings.seriesNotFound, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Button(onClick = onBack) {
                    Text(strings.goBack)
                }
            }
        }
        return
    }

    val isTelevision = rememberIsTelevision()
    var selectedSeasonNumber by rememberSaveable(series.id) {
        mutableIntStateOf(series.seasons.firstOrNull()?.seasonNumber ?: 1)
    }
    val activeSeason = series.seasons.firstOrNull { it.seasonNumber == selectedSeasonNumber }
        ?: series.seasons.firstOrNull()

    val seriesTitle = series.localizedTitle(appLang)
    val seriesSynopsis = series.localizedSynopsis(appLang)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val metrics = computeAdaptiveMetrics(maxWidth, isTelevision)
        val hp = metrics.horizontalPadding

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("series_detail_${series.id}"),
            contentPadding = PaddingValues(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Top Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (metrics.layoutClass == ToonLayoutClass.COMPACT) 320.dp else 380.dp)
                ) {
                    ToonArtworkImage(
                        artworkKey = series.artworkKey,
                        thumbnailUrl = series.thumbnailUrl,
                        contentDescription = seriesTitle,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        ObsidianCanvas.copy(alpha = 0.4f),
                                        ObsidianCanvas.copy(alpha = 0.55f),
                                        ObsidianCanvas
                                    )
                                )
                            )
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(GlassOverlay)
                                .testTag("series_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.backLabel,
                                tint = TextPrimary
                            )
                        }

                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(GlassOverlay)
                                .testTag("series_favorite_button")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (isFavorite) strings.removeFromFavoritesDesc else strings.addToFavoritesDesc,
                                tint = if (isFavorite) CoralSpark else TextPrimary
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = hp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ContentStatusBadge(status = series.contentStatus)
                            val seasonCountLabel = if (series.seasons.size == 1) strings.seasonWord else strings.seasonsWord
                            Text(
                                text = "${series.releaseYear} • ${series.ageRating} • ${series.seasons.size} $seasonCountLabel",
                                style = MaterialTheme.typography.labelMedium,
                                color = EnchantedGold
                            )
                        }
                        Text(
                            text = seriesTitle,
                            style = MaterialTheme.typography.displayLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = series.categories.joinToString(" • ") { strings.categoryName(it) },
                            style = MaterialTheme.typography.labelLarge,
                            color = LuminousCyan
                        )
                    }
                }
            }

            // Synopsis + Primary CTA + Honest Language Availability Ribbon
            item {
                Column(
                    modifier = Modifier.padding(horizontal = hp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = seriesSynopsis,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary
                    )

                    val resumeCandidate = series.allEpisodes.firstOrNull { watchProgressMap[it.id] != null }
                    val targetEpisode = resumeCandidate ?: series.allEpisodes.firstOrNull()
                    if (targetEpisode != null) {
                        val actionWord = if (resumeCandidate != null) strings.resumeLabel else strings.playLabel
                        Button(
                            onClick = { onPlayEpisode(targetEpisode) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LuminousCyan,
                                contentColor = ObsidianCanvas
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("series_play_primary")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "$actionWord S${targetEpisode.seasonNumber} E${targetEpisode.episodeNumber}: ${targetEpisode.localizedTitle(appLang)}",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Honest Audio & Subtitle Track Availability Ribbon for English, Hindi, Arabic
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = strings.availableLanguagesHeading,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AppLanguage.entries) { langOption ->
                                val hasAudioOrSub = series.availableLanguageCodes.any {
                                    it.equals(langOption.code, ignoreCase = true)
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ElevatedSlate
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (hasAudioOrSub) Icons.Filled.CheckCircle else Icons.Filled.RemoveCircleOutline,
                                            contentDescription = null,
                                            tint = if (hasAudioOrSub) EmeraldPublished else TextMuted,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "${strings.languageDisplayName(langOption)} • ${if (hasAudioOrSub) strings.availableLabel else strings.unavailableLabel}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (hasAudioOrSub) TextPrimary else TextMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Season Tabs
            if (series.seasons.isNotEmpty()) {
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = hp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(series.seasons) { season ->
                            CategoryPill(
                                label = season.localizedTitle(appLang),
                                selected = season.seasonNumber == activeSeason?.seasonNumber,
                                onClick = { selectedSeasonNumber = season.seasonNumber },
                                modifier = Modifier.testTag("season_tab_${season.seasonNumber}")
                            )
                        }
                    }
                }
            }

            // Episodes List
            val episodes = activeSeason?.episodes.orEmpty()
            if (episodes.isEmpty()) {
                item {
                    Text(
                        text = strings.noEpisodesInSeason,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = hp)
                    )
                }
            } else {
                items(episodes, key = { it.id }) { ep ->
                    EpisodeListRow(
                        series = series,
                        episode = ep,
                        progress = watchProgressMap[ep.id],
                        onClick = { onPlayEpisode(ep) },
                        modifier = Modifier.padding(horizontal = hp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EpisodeListRow(
    series: Series,
    episode: Episode,
    progress: WatchProgressEntity?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalToonStrings.current
    val appLang = strings.language
    val epTitle = episode.localizedTitle(appLang)
    val epSynopsis = episode.localizedSynopsis(appLang)
    val playableAudioCount = episode.mediaSource.audioTracks.count {
        it.isPlayable || episode.mediaSource.hasConfiguredStream
    }
    val playableSubCount = episode.mediaSource.subtitleTracks.count {
        it.isPlayable || episode.mediaSource.hasConfiguredStream
    }

    val progressFraction = if (progress != null && progress.durationMs > 0L) {
        (progress.positionMs.toFloat() / progress.durationMs.toFloat()).coerceIn(0.02f, 1f)
    } else {
        0f
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("series_episode_${episode.id}")
            .toonFocusableCard(
                shape = RoundedCornerShape(18.dp),
                onClick = onClick
            )
            .background(MidnightSurface)
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(136.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                ToonArtworkImage(
                    artworkKey = episode.artworkKey,
                    thumbnailUrl = episode.thumbnailUrl ?: series.thumbnailUrl,
                    contentDescription = epTitle,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianCanvas.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(shape = CircleShape, color = GlassOverlay, modifier = Modifier.size(36.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "${strings.playLabel} $epTitle",
                                tint = LuminousCyan,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
                if (progressFraction > 0f) {
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .align(Alignment.BottomCenter),
                        color = LuminousCyan,
                        trackColor = OutlineSubtle
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "E${episode.episodeNumber} • ${episode.durationMinutes} ${strings.minUnit}",
                        style = MaterialTheme.typography.labelMedium,
                        color = EnchantedGold
                    )
                    ContentStatusBadge(status = episode.contentStatus)
                }
                Text(
                    text = epTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = epSynopsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = LuminousCyan, modifier = Modifier.size(14.dp))
                        Text(
                            text = String.format(strings.audioTrackCount, playableAudioCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.ClosedCaption, contentDescription = null, tint = LuminousCyan, modifier = Modifier.size(14.dp))
                        Text(
                            text = String.format(strings.subtitleTrackCount, playableSubCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}
