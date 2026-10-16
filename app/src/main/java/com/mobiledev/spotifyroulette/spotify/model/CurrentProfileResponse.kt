package com.mobiledev.spotifyroulette.spotify.model

import com.google.gson.annotations.SerializedName

data class CurrentProfileResponse(
    val id: String,
    @SerializedName("display_name") val displayName: String,
    val product: String, // Subscription tier
    val images: List<SpotifyImage>
)

data class SpotifyImage(
    val url: String
)