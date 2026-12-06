package com.mobiledev.spotifyroulette.network.model

data class Player(
    val endpointID: String,
    val displayName: String,
    val profilePicUrl: String?,
    val isHost: Boolean = false,
    val score: Int = 0
)
