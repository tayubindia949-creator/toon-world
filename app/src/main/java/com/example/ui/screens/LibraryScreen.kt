package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalToonStrings
import com.example.ui.ToonWorldUiState
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.SeriesPosterCard
import com.example.ui.components.computeAdaptiveMetrics
import com.example.ui.components.rememberIsTelevision
import com.example.ui.theme.CoralSpark
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun LibraryScreen(
    uiState: ToonWorldUiState,
    onOpenSeries: (String) -> Unit,
    onPlayEpisode: (seriesId: String, episodeId: String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRemoveContinueWatching: (String) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isTelevision = rememberIsTelevision()
    val strings = LocalToonStrings.current
    val favoriteSeries = uiState.allSeries.filter { it.id in uiState.favoriteSeriesIds }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val metrics = computeAdaptiveMetrics(maxWidth, isTelevision)
        val hp = metrics.horizontalPadding

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("library_screen"),
            contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            item {
                Text(
                    text = strings.myListTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = hp)
                )
            }

            // Continue Watching Section
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.continueWatching,
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        if (uiState.continueWatching.isNotEmpty()) {
                            TextButton(onClick = onClearHistory) {
                                Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = CoralSpark)
                                Text(" ${strings.clearLabel}", color = CoralSpark)
                            }
                        }
                    }

                    if (uiState.continueWatching.isEmpty()) {
                        EmptySectionBanner(
                            icon = Icons.Filled.History,
                            title = strings.noEpisodesInProgress,
                            subtitle = strings.noEpisodesInProgressHint,
                            modifier = Modifier.padding(horizontal = hp)
                        )
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = hp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(uiState.continueWatching, key = { it.episode.id }) { item ->
                                ContinueWatchingCard(
                                    item = item,
                                    onResume = { onPlayEpisode(item.series.id, item.episode.id) },
                                    onRemove = { onRemoveContinueWatching(item.episode.id) }
                                )
                            }
                        }
                    }
                }
            }

            // Favorites Section
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "${strings.favoriteSeriesHeading} (${favoriteSeries.size})",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = hp)
                    )

                    if (favoriteSeries.isEmpty()) {
                        EmptySectionBanner(
                            icon = Icons.Filled.FavoriteBorder,
                            title = strings.favoritesEmptyTitle,
                            subtitle = strings.favoritesEmptyHint,
                            modifier = Modifier.padding(horizontal = hp)
                        )
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = hp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(favoriteSeries, key = { it.id }) { series ->
                                SeriesPosterCard(
                                    series = series,
                                    isFavorite = true,
                                    onClick = { onOpenSeries(series.id) },
                                    onToggleFavorite = { onToggleFavorite(series.id) },
                                    modifier = Modifier.size(width = 264.dp, height = 270.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptySectionBanner(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Icon(icon, contentDescription = null, tint = LuminousCyan, modifier = Modifier.size(32.dp))
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}
