package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalToonStrings
import com.example.model.ContentStatus
import com.example.model.Episode
import com.example.model.Series
import com.example.ui.ContinueWatchingItem
import com.example.ui.theme.AmberDemo
import com.example.ui.theme.CoralSpark
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.EmeraldPublished
import com.example.ui.theme.EnchantedGold
import com.example.ui.theme.GlassOverlay
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ContentStatusBadge(
    status: ContentStatus,
    modifier: Modifier = Modifier
) {
    val strings = LocalToonStrings.current
    val isPublished = status == ContentStatus.PUBLISHED
    val color = if (isPublished) EmeraldPublished else AmberDemo
    val label = if (isPublished) strings.publishedBadge else strings.demoPreviewBadge

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.16f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun CategoryPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (selected) LuminousCyan else ElevatedSlate
    val textColor = if (selected) ObsidianCanvas else TextPrimary

    Box(
        modifier = modifier
            .toonFocusableCard(
                shape = RoundedCornerShape(999.dp),
                defaultBorderColor = if (selected) LuminousCyan else OutlineSubtle,
                focusScale = 1.04f,
                onClick = onClick
            )
            .background(bgColor)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
fun SeriesPosterCard(
    series: Series,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalToonStrings.current
    val lang = strings.language
    val localizedTitle = series.localizedTitle(lang)
    val categoriesText = series.categories.take(2).joinToString(" • ") { strings.categoryName(it) }
    val audioCount = series.availableAudioLanguageCodes.size
    val epsLabel = String.format(strings.episodeCountShort, series.allEpisodes.size)

    Box(
        modifier = modifier
            .testTag("series_card_${series.id}")
            .toonFocusableCard(
                shape = RoundedCornerShape(18.dp),
                onClick = onClick
            )
            .background(MidnightSurface)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
            ) {
                ToonArtworkImage(
                    artworkKey = series.artworkKey,
                    thumbnailUrl = series.thumbnailUrl,
                    contentDescription = localizedTitle,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    ObsidianCanvas.copy(alpha = 0.2f),
                                    MidnightSurface
                                )
                            )
                        )
                )
                ContentStatusBadge(
                    status = series.contentStatus,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                )
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .testTag("favorite_btn_${series.id}")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (isFavorite) strings.removeFromFavoritesDesc else strings.addToFavoritesDesc,
                        tint = if (isFavorite) CoralSpark else TextPrimary
                    )
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = localizedTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = categoriesText,
                    style = MaterialTheme.typography.bodySmall,
                    color = EnchantedGold,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Language,
                        contentDescription = null,
                        tint = LuminousCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${String.format(strings.audioTrackCount, audioCount)} • $epsLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun EpisodeRailCard(
    series: Series,
    episode: Episode,
    badgeLabel: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalToonStrings.current
    val lang = strings.language
    val seriesTitle = series.localizedTitle(lang)
    val episodeTitle = episode.localizedTitle(lang)
    val playableAudioCount = episode.mediaSource.audioTracks.count {
        it.isPlayable || episode.mediaSource.hasConfiguredStream
    }
    val playableSubCount = episode.mediaSource.subtitleTracks.count {
        it.isPlayable || episode.mediaSource.hasConfiguredStream
    }

    Box(
        modifier = modifier
            .width(268.dp)
            .testTag("episode_card_${episode.id}")
            .toonFocusableCard(
                shape = RoundedCornerShape(16.dp),
                onClick = onClick
            )
            .background(MidnightSurface)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            ) {
                ToonArtworkImage(
                    artworkKey = episode.artworkKey,
                    thumbnailUrl = episode.thumbnailUrl ?: series.thumbnailUrl,
                    contentDescription = "$seriesTitle - $episodeTitle",
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, ObsidianCanvas.copy(alpha = 0.72f))
                            )
                        )
                )
                if (badgeLabel != null) {
                    Surface(
                        color = CoralSpark,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianCanvas,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = GlassOverlay,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "${strings.playLabel} $episodeTitle",
                            tint = LuminousCyan,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Text(
                    text = "S${episode.seasonNumber} E${episode.episodeNumber} • ${episode.durationMinutes} ${strings.minUnit}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                )
                ContentStatusBadge(
                    status = episode.contentStatus,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                )
            }
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = episodeTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$seriesTitle • ${String.format(strings.audioTrackCount, playableAudioCount)} • ${String.format(strings.subtitleTrackCount, playableSubCount)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ContinueWatchingCard(
    item: ContinueWatchingItem,
    onResume: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalToonStrings.current
    val lang = strings.language
    val episodeTitle = item.episode.localizedTitle(lang)
    val seriesTitle = item.series.localizedTitle(lang)

    Box(
        modifier = modifier
            .width(278.dp)
            .testTag("continue_card_${item.episode.id}")
            .toonFocusableCard(
                shape = RoundedCornerShape(16.dp),
                onClick = onResume
            )
            .background(MidnightSurface)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            ) {
                ToonArtworkImage(
                    artworkKey = item.episode.artworkKey,
                    thumbnailUrl = item.episode.thumbnailUrl ?: item.series.thumbnailUrl,
                    contentDescription = episodeTitle,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, ObsidianCanvas.copy(alpha = 0.75f))
                            )
                        )
                )
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = strings.clearLabel,
                        tint = TextPrimary
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = LuminousCyan,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "${strings.resumeLabel} $episodeTitle",
                            tint = ObsidianCanvas,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { item.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .align(Alignment.BottomCenter),
                    color = LuminousCyan,
                    trackColor = OutlineSubtle
                )
            }
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = episodeTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$seriesTitle • S${item.episode.seasonNumber} E${item.episode.episodeNumber}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}
