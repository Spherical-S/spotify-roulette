package com.mobiledev.spotifyroulette.spotify.model

import com.google.gson.annotations.SerializedName

data class TrackObject(
    val id: String?,
    val name: String?,
    @SerializedName("is_playable") val isPlayable: Boolean? = true,
    @SerializedName("is_local") val isLocal: Boolean? = false,
    val type: String? = "track",
    val artists: List<ArtistObject>? = emptyList(),
    val album: AlbumObject? = null,
)

data class ArtistObject(
    val name: String?,
)

data class AlbumObject(
    val images: List<SpotifyImage>? = emptyList(),
)
