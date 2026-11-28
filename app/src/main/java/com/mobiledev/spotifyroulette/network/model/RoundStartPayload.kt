package com.mobiledev.spotifyroulette.network.model

import com.mobiledev.spotifyroulette.spotify.model.Song

data class RoundStartPayload(
    val roundNumber: Int,
    val song: Song,
    val eligiblePlayers: List<Player> = emptyList()
)
