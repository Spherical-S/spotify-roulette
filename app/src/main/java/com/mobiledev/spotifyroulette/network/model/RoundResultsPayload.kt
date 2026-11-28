package com.mobiledev.spotifyroulette.network.model

import com.mobiledev.spotifyroulette.spotify.model.Song

data class PlayerScore(
    val player: Player,
    val scoreDelta: Int,
    val totalScore: Int
)

data class RoundResultsPayload(
    val roundNumber: Int,
    val song: Song,
    val correctOwners: List<Player>, // Supports multiple owners for shared songs
    val voteBreakdown: Map<String, List<String>>, // voterEndpointId -> list of votedForEndpointIds, person voting and who they voted for
    val playerScores: List<PlayerScore>
)
