package com.mobiledev.spotifyroulette.network.model

data class VotePayload(
    val voterEndpointId: String,
    val votedForEndpointIds: List<String>
)

