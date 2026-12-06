package com.mobiledev.spotifyroulette.network

import android.content.Context
import android.util.Log
import android.widget.Toast
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.mobiledev.spotifyroulette.network.model.GameOverPayload
import com.mobiledev.spotifyroulette.network.model.LobbyMessage
import com.mobiledev.spotifyroulette.network.model.MessageType
import com.mobiledev.spotifyroulette.network.model.Player
import com.mobiledev.spotifyroulette.network.model.RoundResultsPayload
import com.mobiledev.spotifyroulette.network.model.RoundStartPayload
import com.mobiledev.spotifyroulette.network.model.VoteAckPayload
import com.mobiledev.spotifyroulette.network.model.VotePayload
import com.mobiledev.spotifyroulette.spotify.CurrentUser
import com.mobiledev.spotifyroulette.spotify.model.Song

// Handles Google Nearby Connections API network mechanics.
// Responsible for advertising, discovery, connection requests, and raw payload communication
class LobbyManager(context: Context) {

    private val appContext: Context = context.applicationContext
    private val strategy = Strategy.P2P_STAR
    private val connectionsClient = Nearby.getConnectionsClient(appContext)
    private val gson = Gson()

    // Stores the endpoint IDs of all currently connected devices
    val connectedEndpoints = mutableSetOf<String>()

    // Stores the real host endpoint ID when acting as a client
    var hostEndpointId: String? = null
        private set

    // Connection lifecycle callback used when operating as a Host.
    // Handles incoming connection requests from prospective client players.
    private val hostConnectionLifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            if (GameManager.gameStarted) {
                Log.d(TAG, "Host rejected connection request from $endpointId: Game already started")
                rejectConnection(endpointId)
            } else {
                Log.d(TAG, "Host received connection request from endpoint: $endpointId")
                acceptConnection(endpointId, hostPayloadCallback)
            }
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            if (result.status.statusCode == ConnectionsStatusCodes.STATUS_OK) {
                Log.i(TAG, "Client connected successfully: $endpointId")
                connectedEndpoints.add(endpointId)
                // GameManager.notifyStatusMessage("Player Connected!")
            } else {
                Log.d(TAG, "Connection to client failed: ${result.status.statusCode}")
            }
        }

        override fun onDisconnected(endpointId: String) {
            Log.i(TAG, "Client disconnected: $endpointId")
            connectedEndpoints.remove(endpointId)
            GameManager.removePlayerByEndpointId(endpointId)
            // GameManager.notifyStatusMessage("Player Disconnected")
        }
    }

    // Payload callback used when operating as a Host.
    // Receives and processes network messages sent by connected clients.
    private val hostPayloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            val bytes = payload.asBytes()
            if (bytes != null) {
                val jsonString = String(bytes, Charsets.UTF_8)
                try {
                    val message = LobbyMessage.fromJson(jsonString)
                    when (message.type) {
                        MessageType.PLAYER_JOIN -> {
                            if (message.payloadJson != null) {
                                val joiningPlayer = gson.fromJson(message.payloadJson, Player::class.java)
                                val playerWithEndpoint = joiningPlayer.copy(endpointID = endpointId)
                                GameManager.addPlayer(playerWithEndpoint)
                            }
                        }
                        MessageType.PLAYER_SONGS_SYNC -> {
                            if (message.payloadJson != null) {
                                val songListType = object : TypeToken<List<Song>>() {}.type
                                val incomingSongs: List<Song> = gson.fromJson(message.payloadJson, songListType)
                                val player = GameManager.connectedPlayers.find { it.endpointID == endpointId }
                                if (player != null) {
                                    Log.i(TAG, "Host received batch of ${incomingSongs.size} songs from player '${player.displayName}' ($endpointId)")
                                    GameManager.addPlayerSongs(player, incomingSongs)
                                } else {
                                    Log.d(TAG, "Host received batch of ${incomingSongs.size} songs from unknown endpoint: $endpointId")
                                }
                            }
                        }
                        MessageType.SUBMIT_VOTE -> {
                            if (message.payloadJson != null) {
                                val votePayload = gson.fromJson(message.payloadJson, VotePayload::class.java)
                                Log.i(TAG, "Host received SUBMIT_VOTE from ${votePayload.voterEndpointId}")
                                GameManager.registerVote(votePayload.voterEndpointId, votePayload.votedForEndpointIds)
                            }
                        }
                        else -> {}
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error parsing host payload: ${e.message}", e)
                }
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {}
    }

    // Discovery callback used when operating as a Client.
    // Listens for available host lobbies in nearby proximity.
    private val clientDiscoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            Log.d(TAG, "Found host lobby. endpointId: $endpointId)")
            // GameManager.notifyStatusMessage("Connecting to ${info.endpointName}...")

            val myDisplayName = CurrentUser.displayName ?: "Player"
            requestConnection(myDisplayName, endpointId)
        }

        override fun onEndpointLost(endpointId: String) {
            Log.d(TAG, "Host lobby lost: $endpointId")
        }
    }

    // Connection lifecycle callback used when operating as a Client.
    // Handles connection responses from the host.
    private val clientConnectionLifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            Log.d(TAG, "Host accepted connection init. Accepting from client side: $endpointId")
            acceptConnection(endpointId, clientPayloadCallback)
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            if (result.status.statusCode == ConnectionsStatusCodes.STATUS_OK) {
                Log.i(TAG, "Connected to host successfully: $endpointId")
                hostEndpointId = endpointId
                connectedEndpoints.add(endpointId)
                // GameManager.notifyStatusMessage("Connected!")
                stopDiscovery()

                // Send local player details to the host as a PLAYER_JOIN message
                val localPlayer = GameManager.localPlayer ?: Player("CLIENT_LOCAL", CurrentUser.displayName ?: "Player", CurrentUser.profilePicUrl, false)
                val joinMessage = LobbyMessage.create(MessageType.PLAYER_JOIN, localPlayer)
                sendPayload(endpointId, joinMessage)

                // Send local user's song list to the host
                GameManager.syncLocalSongsWithHost()
            } else {
                Log.d(TAG, "Failed to connect to host. Status code: ${result.status.statusCode}")
                // GameManager.notifyStatusMessage("Connection failed")
            }
        }

        override fun onDisconnected(endpointId: String) {
            Log.i(TAG, "Disconnected from host: $endpointId")
            GameManager.handleHostDisconnected()
        }
    }

    // Payload callback used when operating as a Client.
    // Receives and processes network messages sent by the host.
    private val clientPayloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            val bytes = payload.asBytes()
            if (bytes != null) {
                val jsonString = String(bytes, Charsets.UTF_8)
                try {
                    val message = LobbyMessage.fromJson(jsonString)
                    when (message.type) {
                        MessageType.PLAYER_LIST_SYNC -> {
                            if (message.payloadJson != null) {
                                val listType = object : TypeToken<List<Player>>() {}.type
                                val updatedList: List<Player> = gson.fromJson(message.payloadJson, listType)
                                GameManager.updatePlayerListFromHost(updatedList)
                            }
                        }
                        MessageType.START_GAME -> {
                            GameManager.handleGameStarted()
                        }
                        // Handle incoming round start payload sent by host
                        MessageType.ROUND_START -> {
                            if (message.payloadJson != null) {
                                val roundPayload = gson.fromJson(message.payloadJson, RoundStartPayload::class.java)
                                GameManager.handleRoundStart(roundPayload)
                            }
                        }
                        MessageType.ACKNOWLEDGE_VOTE -> {
                            if (message.payloadJson != null) {
                                val ackPayload = gson.fromJson(message.payloadJson, VoteAckPayload::class.java)
                                Log.i(TAG, "Client received ACKNOWLEDGE_VOTE")
                                GameManager.handleAcknowledgeVote(ackPayload)
                            }
                        }

                        MessageType.ROUND_RESULTS -> {
                            if (message.payloadJson != null) {
                                val roundResultsPayload = gson.fromJson(message.payloadJson, RoundResultsPayload::class.java)
                                GameManager.handleEndRound(roundResultsPayload)
                            }
                        }
                        MessageType.GAME_OVER -> {
                            if (message.payloadJson != null) {
                                val gameOverPayload = gson.fromJson(message.payloadJson, GameOverPayload::class.java)
                                GameManager.handleGameOver(gameOverPayload)
                            }
                        }

                        else -> {}
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error parsing client payload: ${e.message}", e)
                }
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {}
    }

    // Starts advertising this device so nearby clients can discover and join the lobby.
    fun startAdvertising() {
        val advertisingOptions = AdvertisingOptions.Builder().setStrategy(strategy).build()
        val hostName = "SpotifyRouletteHost"

        connectionsClient.startAdvertising(
            hostName,
            SERVICE_ID,
            hostConnectionLifecycleCallback,
            advertisingOptions
        ).addOnSuccessListener {
            Log.i(TAG, "Advertising started successfully.")
        }.addOnFailureListener { error ->
            val code = (error as? ApiException)?.statusCode
            Log.e(TAG, "startAdvertising failed with status code: $code", error)
            Toast.makeText(appContext, "Failed to start lobby. Please check permissions.", Toast.LENGTH_LONG).show()
        }
    }

    // Starts searching for a lobby
    fun startDiscovery() {
        val discoveryOptions = DiscoveryOptions.Builder().setStrategy(strategy).build()

        connectionsClient.startDiscovery(
            SERVICE_ID,
            clientDiscoveryCallback,
            discoveryOptions
        ).addOnSuccessListener {
            Log.i(TAG, "Discovery started successfully.")
        }.addOnFailureListener { error ->
            val code = (error as? ApiException)?.statusCode
            Log.e(TAG, "startDiscovery failed with status code: $code", error)
            Toast.makeText(appContext, "Failed to find lobby. Please check permissions.", Toast.LENGTH_LONG).show()
        }
    }

    fun stopAdvertising() {
        connectionsClient.stopAdvertising()
    }

    fun stopDiscovery() {
        connectionsClient.stopDiscovery()
    }

    fun acceptConnection(endpointId: String, payloadCallback: PayloadCallback) {
        connectionsClient.acceptConnection(endpointId, payloadCallback)
    }

    fun rejectConnection(endpointId: String) {
        connectionsClient.rejectConnection(endpointId)
    }

    fun requestConnection(myName: String, endpointId: String) {
        connectionsClient.requestConnection(myName, endpointId, clientConnectionLifecycleCallback)
    }

    // Sends a LobbyMessage payload to a specific connected endpoint.
    fun sendPayload(endpointId: String, message: LobbyMessage) {
        val jsonString = message.toJson()
        val bytes = jsonString.toByteArray(Charsets.UTF_8)
        connectionsClient.sendPayload(endpointId, Payload.fromBytes(bytes))
    }

    // Broadcasts a LobbyMessage payload to all currently connected endpoints.
    fun broadcastPayload(message: LobbyMessage) {
        val jsonString = message.toJson()
        val bytes = jsonString.toByteArray(Charsets.UTF_8)
        for (endpointId in connectedEndpoints) {
            connectionsClient.sendPayload(endpointId, Payload.fromBytes(bytes))
        }
    }

    // Disconnects from all endpoints and stops advertising and discovery.
    fun stopAll() {
        stopAdvertising()
        stopDiscovery()
        connectionsClient.stopAllEndpoints()
        connectedEndpoints.clear()
        hostEndpointId = null
    }

    companion object {
        private const val TAG = "LobbyManager"
        private const val SERVICE_ID = "com.mobiledev.spotifyroulette"
    }
}
