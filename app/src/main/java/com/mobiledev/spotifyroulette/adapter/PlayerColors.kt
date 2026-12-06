package com.mobiledev.spotifyroulette.adapter

import androidx.core.graphics.toColorInt
import com.mobiledev.spotifyroulette.network.GameManager
import com.mobiledev.spotifyroulette.network.model.Player
import kotlin.math.abs

object PlayerColors {
    val palette = listOf(
        "#1DB954".toColorInt(), // Spotify Green
        "#AB47BC".toColorInt(), // Purple
        "#29B6F6".toColorInt(), // Cyan
        "#FFA726".toColorInt(), // Orange
        "#EC407A".toColorInt()  // Hot Pink
    )

    fun getColorForPlayer(player: Player, fallbackIndex: Int = 0): Int {
        val index = GameManager.connectedPlayers.indexOfFirst { it.endpointID == player.endpointID }
        val rawIndex = if (index >= 0) index else maxOf(0, fallbackIndex)
        val colorIndex = abs(rawIndex) % palette.size
        return palette[colorIndex]
    }
}