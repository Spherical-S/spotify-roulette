package com.mobiledev.spotifyroulette.spotify.model

data class Song(
    val spotifyId: String,
    val name: String,
    val artist: String,
    val imageUrl: String,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Song) return false
        return spotifyId == other.spotifyId
    }

    override fun hashCode(): Int {
        return spotifyId.hashCode()
    }
}
