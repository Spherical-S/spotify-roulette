package com.mobiledev.spotifyroulette.spotify.model

data class TopTracksResponse(
    val total: Int = 0,
    val items: List<TrackObject> = emptyList(),
)
