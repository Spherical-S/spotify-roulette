package com.mobiledev.spotifyroulette.network.model

data class VoteAckPayload(
    val voterEndpointId: String,
    val success: Boolean,
    val errorMessage: String? = null
)
