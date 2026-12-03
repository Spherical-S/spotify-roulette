package com.mobiledev.spotifyroulette.network.model

data class VoteAckPayload(
    val voterEndpointId: String,
    val votedForEndpointIds: List<String> = emptyList()
)
