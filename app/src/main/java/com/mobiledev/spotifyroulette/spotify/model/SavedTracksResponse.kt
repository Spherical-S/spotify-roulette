package com.mobiledev.spotifyroulette.spotify.model

data class SavedTracksResponse(
    val total: Int = 0,
    val items: List<SavedTrackItem> = emptyList(),
)

data class SavedTrackItem(
    val track: TrackObject? = null,
)
