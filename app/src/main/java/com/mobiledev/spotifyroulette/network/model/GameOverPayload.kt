package com.mobiledev.spotifyroulette.network.model

data class GameOverPayload(
    val winner: Player?, // Primary winner
    val finalStandings: List<Player> // Sorted list of players with final standings
)
