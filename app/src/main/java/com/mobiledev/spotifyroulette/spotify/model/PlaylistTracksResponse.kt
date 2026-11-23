package com.mobiledev.spotifyroulette.spotify.model

data class PlaylistTracksResponse(
    val total: Int = 0,
    val items: List<PlaylistItem> = emptyList(),
)

data class PlaylistItem(
    val item: TrackObject? = null,
)
