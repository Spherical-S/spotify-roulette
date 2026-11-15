package com.mobiledev.spotifyroulette.network

data class Player (
    val endpointID: String,
    val displayName: String,
    val isHost: Boolean = false
)