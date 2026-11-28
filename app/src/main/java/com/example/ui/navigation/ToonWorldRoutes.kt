package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
object DiscoverRoute

@Serializable
object LibraryRoute

@Serializable
object SettingsRoute

@Serializable
data class SeriesDetailRoute(val seriesId: String)

@Serializable
data class PlayerRoute(val seriesId: String, val episodeId: String)
