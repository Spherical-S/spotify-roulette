package com.mobiledev.spotifyroulette.spotify.model

data class PlaylistsResponse(
    val items: List<PlaylistObject> = emptyList(),
)

data class PlaylistObject(
    val id: String,
    val name: String? = null,
    val tracks: PlaylistTracksTotal? = null,
)

data class PlaylistTracksTotal(
    val total: Int = 0,
)
