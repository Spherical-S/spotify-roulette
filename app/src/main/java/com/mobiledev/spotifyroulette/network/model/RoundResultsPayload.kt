package com.mobiledev.spotifyroulette.network.model

import com.mobiledev.spotifyroulette.spotify.model.Song

data class PlayerScore(
    val player: Player,
    val votedFor: List<Player> = emptyList(),
    val scoreDelta: Int,
    val totalScore: Int,
)

data class RoundResultsPayload(
    val roundNumber: Int,
    val song: Song,
    val correctOwners: List<Player>, // Supports multiple owners for shared songs
    val playerScores: List<PlayerScore>,
)
