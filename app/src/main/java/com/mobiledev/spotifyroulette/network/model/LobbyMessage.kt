package com.mobiledev.spotifyroulette.network.model

import com.google.gson.Gson

// Define the different message types sent over the network between connected players.
enum class MessageType {
    PLAYER_JOIN,        // Sent by a client to join the host's lobby
    PLAYER_LIST_SYNC,   // Sent by host to broadcast the updated list of players to all clients
    PLAYER_SONGS_SYNC,  // Sent by a client to send a batch of songs to the host
    START_GAME,         // Sent by host to notify clients that the game is starting
    ROUND_START,        // Sent by host to start a new game round with a song
    SUBMIT_VOTE,        // Sent by client to host to submit a vote for a song owner
    ACKNOWLEDGE_VOTE,   // Sent by host to client acknowledging receipt of their vote
    ROUND_RESULTS,      // Sent by host to broadcast round results and scores
    GAME_OVER,          // Sent by host when a player reaches the point threshold
    RESTART_GAME        // Sent by host to reset game state and play again (resets scores and round to 1)
}

// Wrapper class for all network payload data exchanged via Nearby Connections.
// Contains a message type and an optional JSON string payload.
data class LobbyMessage(
    val type: MessageType,
    val payloadJson: String? = null
) {

    // Converts this LobbyMessage object into a JSON string to transmit
    fun toJson(): String {
        return gson.toJson(this)
    }

    companion object {
        private val gson = Gson()

        // Helper function to construct a LobbyMessage object.
        // Automatically serializes the optional data object into a JSON string.
        fun create(type: MessageType, data: Any? = null): LobbyMessage {
            var jsonString: String? = null
            if (data != null) {
                jsonString = gson.toJson(data)
            }
            return LobbyMessage(type, jsonString)
        }

        // Parse a JSON string into a LobbyMessage object.
        fun fromJson(jsonString: String): LobbyMessage {
            return gson.fromJson(jsonString, LobbyMessage::class.java)
        }
    }
}
