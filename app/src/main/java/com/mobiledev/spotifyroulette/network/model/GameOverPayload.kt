package com.mobiledev.spotifyroulette.network.model

data class GameOverPayload(
    val winner: Player,
    val finalStandings: List<Player>,
)
