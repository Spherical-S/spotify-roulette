package com.mobiledev.spotifyroulette.network.model

data class VotingData(
    // List of players this voter guessed/voted for in the current round
    val votedFor: List<Player> = emptyList(),

    // How many points this voter earned in the current round (guess points + speed bonus)
    val pointsEarned: Int = 0
)

