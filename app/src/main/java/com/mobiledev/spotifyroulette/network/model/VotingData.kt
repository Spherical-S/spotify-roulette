package com.mobiledev.spotifyroulette.network.model

data class VotingData(
    // List of players who voted for this player in this round
    val whoVotedForThis: List<Player> = emptyList(),

    // How many points this player earned in the current round
    val pointsEarned: Int = 0
)
