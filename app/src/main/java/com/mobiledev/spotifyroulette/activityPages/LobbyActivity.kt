package com.mobiledev.spotifyroulette.activityPages

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import com.google.android.gms.nearby.connection.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.mobiledev.spotifyroulette.R
import com.mobiledev.spotifyroulette.adapter.PlayerAdapter
import com.mobiledev.spotifyroulette.network.LobbyManager
import com.mobiledev.spotifyroulette.network.model.Player
import com.mobiledev.spotifyroulette.spotify.CurrentUser

class LobbyActivity : AppCompatActivity() {

    private lateinit var lobbyManager: LobbyManager
    private lateinit var playerRecycler: RecyclerView
    private lateinit var playerAdapter: PlayerAdapter
    private lateinit var playerCountText: TextView
    private lateinit var btnStartGame: Button
    private lateinit var btnLeaveLobby: Button
    private var isHost: Boolean = false
    private val playersList = mutableListOf<Player>()
    private val gson = Gson()
    private var hostEndpointId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lobby)

        // Initialize LobbyManager then we check if user is a host or a normal player
        lobbyManager = LobbyManager(this)
        isHost = intent.getBooleanExtra(EXTRA_IS_HOST, false)
        hostEndpointId = intent.getStringExtra(EXTRA_ENDPOINT_ID)


        playerRecycler = findViewById(R.id.playerRecycler)
        playerAdapter = PlayerAdapter()
        playerRecycler.adapter = playerAdapter

        playerCountText = findViewById(R.id.playerCountText)
        btnStartGame = findViewById(R.id.btnStartGame)
        btnLeaveLobby = findViewById(R.id.btnLeaveLobby)

        // add player to the player list. If the user is a host, they will be the first player in the list
        val name = CurrentUser.displayName ?: "Player"
        val player = Player("LOCAL", name, isHost)
        playersList.add(player)
        updatePlayerList()

        if (isHost) {
            // Start button shows up for the host and is enabled when the host is ready to start the game
            btnStartGame.text = getString(R.string.start_game)
            btnStartGame.isEnabled = true
            btnStartGame.alpha = 1.0f

            lobbyManager.startAdvertising(hostConnectionLifecycleCallback)

        } else {
            // Only the host can start a game, so for normal player the button will be there but it will be opaque and it will say "waiting for host"
            btnStartGame.text = getString(R.string.waiting_for_host)
            btnStartGame.isEnabled = false
            btnStartGame.alpha = 0.5f

            Toast.makeText(this, "Searching for Lobby...", Toast.LENGTH_SHORT).show()
            lobbyManager.startDiscovery(clientDiscoveryCallback)
        }

        btnLeaveLobby.setOnClickListener {
            leaveLobby()
        }

        btnStartGame.setOnClickListener {
            if (isHost) {
                startGame()
            }
        }

    }

    // this is for when isHost = true
    // accepts connection requests from the regular players
    // removes players and shows the updated list when a player leaves the lobby
    private val hostConnectionLifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            lobbyManager.acceptConnection(endpointId, hostPayloadCallback)
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            if(result.status.statusCode == ConnectionsStatusCodes.STATUS_OK){
                lobbyManager.connectedEndpoints.add(endpointId)
                Toast.makeText(this@LobbyActivity, "Player Connected!", Toast.LENGTH_SHORT).show()
            }
        }

        override fun onDisconnected(endpointId: String) {
            lobbyManager.connectedEndpoints.remove(endpointId)
            playersList.removeAll { it.endpointID == endpointId }
            updatePlayerList()
            broadcastPlayerList()
            Toast.makeText(this@LobbyActivity, "Player Disconnected", Toast.LENGTH_SHORT).show()
        }
    }

    // deserializes player info (JSON) received from newly connected players.
    // adds the new player to [playersList]
    // shows the updated list to all the people in the lobby (it syncs basically)
    private val hostPayloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            payload.asBytes()?.let { bytes ->
                val json = String(bytes, Charsets.UTF_8)
                val receivedPlayer = gson.fromJson(json, Player::class.java).copy(endpointID = endpointId)

                if (!playersList.any { it.endpointID == receivedPlayer.endpointID }) {
                    playersList.add(receivedPlayer)
                    updatePlayerList()
                    broadcastPlayerList()
                }
            }

        }
        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {}
    }

    // This is for when isHost = false
    // starts discovery to find the host
    // sends a request to join the host
    private val clientDiscoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            Log.d(TAG, "Found Host: ${info.endpointName}")
            Toast.makeText(this@LobbyActivity, "Connecting to ${info.endpointName}...", Toast.LENGTH_SHORT).show()

            val name = CurrentUser.displayName ?: Build.MODEL
            lobbyManager.requestConnection(name, endpointId, clientConnectionLifecycleCallback)
        }
        override fun onEndpointLost(endpointId: String) {
            Log.d(TAG, "Host lost: $endpointId")
        }
    }

    // accepts connection when the host responds
    // when connected, stops searching for lobbies and sends your player name to the host
    // if the host leaves the lobby, it takes everybody back to the homescreen
    private val clientConnectionLifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            lobbyManager.acceptConnection(endpointId, clientPayloadCallback)
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            if (result.status.statusCode == ConnectionsStatusCodes.STATUS_OK) {
                hostEndpointId = endpointId
                Toast.makeText(this@LobbyActivity, "Connected!", Toast.LENGTH_SHORT).show()

                lobbyManager.stopDiscovery()

                val name = CurrentUser.displayName ?: "Player"
                val player = Player("CLIENT", name, false)
                val json = gson.toJson(player)
                lobbyManager.sendPayload(endpointId, json.toByteArray(Charsets.UTF_8))
            } else {
                Toast.makeText(this@LobbyActivity, "Connection failed", Toast.LENGTH_SHORT).show()
            }
        }

        override fun onDisconnected(endpointId: String) {
            Toast.makeText(this@LobbyActivity, "Disconnected", Toast.LENGTH_SHORT).show()
            leaveLobby()
        }

    }

    // whenever someone joins or leaves, the host sends the updated player list to all the people in the lobby
    // syncs the screen with the updated list
    private val clientPayloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            payload.asBytes()?.let { bytes ->
                val json = String(bytes, Charsets.UTF_8)
                val type = object : TypeToken<List<Player>>() {}.type
                val updatedList: List<Player> = gson.fromJson(json, type)

                playersList.clear()
                playersList.addAll(updatedList)
                updatePlayerList()
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {}
    }

    private fun broadcastPlayerList() {
        val json = gson.toJson(playersList)
        lobbyManager.broadcastPayload(json.toByteArray(Charsets.UTF_8))
    }

    fun updatePlayerList() {
        playerAdapter.updatePlayers(playersList)
        playerCountText.text = getString(R.string.connected_players, playersList.size)
    }

    private fun startGame() {
        //need to start game (needs to be implemented)
        Toast.makeText(this, "Starting game...", Toast.LENGTH_SHORT).show()
    }

    private fun leaveLobby() {
        lobbyManager.stopAll()
        val intent = Intent(this, HomeScreenActivity::class.java)
        startActivity(intent)
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        lobbyManager.stopAll()
    }

    companion object {

        private const val TAG = "LobbyActivity"
        const val EXTRA_IS_HOST = "IS_HOST"
        const val EXTRA_ENDPOINT_ID = "ENDPOINT_ID"
    }
}