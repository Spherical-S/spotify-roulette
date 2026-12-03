package com.mobiledev.spotifyroulette.network

import android.content.Context
import android.util.Log
import com.mobiledev.spotifyroulette.network.model.LobbyMessage
import com.mobiledev.spotifyroulette.network.model.MessageType
import com.mobiledev.spotifyroulette.network.model.Player
import com.mobiledev.spotifyroulette.network.model.RoundStartPayload
import com.mobiledev.spotifyroulette.network.model.VoteAckPayload
import com.mobiledev.spotifyroulette.network.model.VotingData
import com.mobiledev.spotifyroulette.spotify.CurrentUser
import com.mobiledev.spotifyroulette.spotify.SpotifyRemoteManager
import com.mobiledev.spotifyroulette.spotify.model.Song
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

// Interface for activities or UI components to receive game and lobby state updates
interface GameManagerListener {
    // Called whenever the connected player list changes
    fun onPlayersUpdated(players: List<Player>)

    // Called when a status or toast message should be displayed to the user
    fun onStatusMessage(message: String)

    // Called when the host leaves or closes the lobby
    fun onHostDisconnected()

    // Called when the game is started by the host
    fun onGameStarted()

    // Called when a new round starts, providing the front-end UI with the round payload
    fun onNewRound(payload: RoundStartPayload)
}

// Centralized singleton manager controlling the overall state of the game
object GameManager {

    // =========================================================================
    // 1. CONSTANTS & SERVICE DEPENDENCIES
    // =========================================================================

    private const val TAG = "GameManager"
    const val WINNING_SCORE = 50

    lateinit var lobbyManager: LobbyManager
        private set

    // =========================================================================
    // 2. GAME & NETWORK STATE PROPERTIES
    // =========================================================================

    // --- Player & Host State ---

    var isHost: Boolean = false
        private set

    // Represents the player object for the host of the lobby (could be the local user)
    var hostPlayer: Player? = null
        private set

    // Represents the local player object for this device (could be the same as hostPlayer)
    var localPlayer: Player? = null
        private set

    val connectedPlayers: CopyOnWriteArrayList<Player> = CopyOnWriteArrayList()

    // --- Song Data & Tracking ---

    // Key: Song object, Value: List of players who have this song in their library (Host only)
    val songMap: ConcurrentHashMap<Song, CopyOnWriteArrayList<Player>> = ConcurrentHashMap()

    // Tracks song IDs that have already been sent to the host (Client only)
    private val sentSongIds: MutableSet<String> = ConcurrentHashMap.newKeySet()

    // Tracks songs that have already been played in the current game session
    private val playedSongs: MutableSet<Song> = ConcurrentHashMap.newKeySet()

    // Holds the current active song selected for the round
    var currentSong: Song? = null

    // --- Game & Round Progress ---

    // Has the game started?
    var gameStarted: Boolean = false

    // Tracks the next round number
    var nextRoundNumber: Int = 0

    // Current rounds payload
    var currentRoundPayload: RoundStartPayload? = null

    // --- Voting & Points State ---

    // Key: Player, Value: VotingData (list of players who voted for this player, points earned in the current round)
    val currentRoundRegisteredVotes: ConcurrentHashMap<Player, VotingData> = ConcurrentHashMap()

    // Holds players whose votes have been acknowledged in the current round
    val receivedVotesFrom: CopyOnWriteArrayList<Player> = CopyOnWriteArrayList()

    // Key: Player, Value: Total cumulative points across all rounds
    val totalPointsPerPlayer: ConcurrentHashMap<Player, Int> = ConcurrentHashMap()

    // --- UI Listener ---

    // Active listener for UI updates
    var listener: GameManagerListener? = null

    // =========================================================================
    // 3. INITIALIZATION & LIFECYCLE MANAGEMENT
    // =========================================================================

    // Initializes GameManager with application context and prepares LobbyManager.
    // Must be called before starting or joining a lobby.
    fun init(context: Context) {
        if (!::lobbyManager.isInitialized) {
            lobbyManager = LobbyManager(context.applicationContext)
        }
    }

    // Leaves the current lobby and resets state.
    fun leaveLobby() {
        SpotifyRemoteManager.pauseTrack() // Stop music playback

        // Clear listener to prevent redundant disconnect callback when leaving voluntarily
        listener = null

        lobbyManager.stopAll()
        resetState()
        notifyPlayersUpdated()
    }

    // Resets round-specific voting data when a new round begins
    fun resetRoundState() {
        receivedVotesFrom.clear()
        currentRoundRegisteredVotes.clear()
    }

    // Resets cumulative game state when restarting the game with the same players
    fun resetGameState() {
        resetRoundState()
        totalPointsPerPlayer.clear()
        playedSongs.clear()
        nextRoundNumber = 0
        currentRoundPayload = null
        currentSong = null
    }

    // Resets all GameManager internal state.
    private fun resetState() {
        connectedPlayers.clear()
        songMap.clear()
        sentSongIds.clear()
        resetGameState()
        isHost = false
        hostPlayer = null
        localPlayer = null
        gameStarted = false
    }

    // =========================================================================
    // 4. LOBBY & PLAYER MANAGEMENT
    // =========================================================================

    // Starts advertising this device as a host lobby
    // Uses CurrentUser as the source of truth for display name
    fun startHosting(localDisplayName: String = CurrentUser.displayName ?: "Player") {
        resetState()
        isHost = true

        val player = Player(endpointID = "HOST_LOCAL", displayName = localDisplayName, isHost = true)
        localPlayer = player
        hostPlayer = player
        connectedPlayers.add(player)

        // Populate songMap with host's own songs
        syncLocalSongsWithHost()

        notifyPlayersUpdated()
        lobbyManager.startAdvertising()
    }

    // Starts discovering nearby host lobbies to join
    // Uses CurrentUser as the source of truth for display name
    fun startJoining(localDisplayName: String = CurrentUser.displayName ?: "Player") {
        resetState()
        isHost = false
        hostPlayer = null

        val player = Player(endpointID = "CLIENT_LOCAL", displayName = localDisplayName, isHost = false)
        localPlayer = player
        connectedPlayers.add(player)

        notifyPlayersUpdated()
        lobbyManager.startDiscovery()
    }

    // Called by Host when a new player joins the lobby.
    // Adds the player to the list and broadcasts the updated list to all clients.
    fun addPlayer(player: Player) {
        val isAlreadyAdded = connectedPlayers.any { it.endpointID == player.endpointID }
        if (!isAlreadyAdded) {
            connectedPlayers.add(player)
            notifyPlayersUpdated()
            broadcastPlayerList()
        }
    }

    // Called by Host when a player disconnects from the lobby.
    // Removes the player and their song associations, and broadcasts the updated list to remaining clients.
    fun removePlayerByEndpointId(endpointId: String) {
        connectedPlayers.removeAll { it.endpointID == endpointId }

        // Remove player's song associations from host songMap
        val iterator = songMap.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            val playerList = entry.value
            playerList.removeAll { it.endpointID == endpointId }
            if (playerList.isEmpty()) {
                iterator.remove() // Remove song if no connected player owns it anymore
            }
        }

        notifyPlayersUpdated()
        broadcastPlayerList()
    }

    // Called by Client when an updated player list is received from the host.
    // Synchronizes local player list and updates hostPlayer reference.
    fun updatePlayerListFromHost(updatedList: List<Player>) {
        connectedPlayers.clear()
        connectedPlayers.addAll(updatedList)

        // Find and assign hostPlayer directly from the synced player list
        hostPlayer = connectedPlayers.find { it.isHost }

        // Sync localPlayer's endpointID with the actual endpointID assigned by the host
        val currentDisplayName = localPlayer?.displayName
        if (currentDisplayName != null) {
            val syncedLocalPlayer = connectedPlayers.find { !it.isHost && it.displayName == currentDisplayName }
            if (syncedLocalPlayer != null) {
                localPlayer = syncedLocalPlayer
            }
        }

        notifyPlayersUpdated()
    }

    // Called when the host leaves or closes the lobby.
    // Notifies UI and cleans up lobby state.
    fun handleHostDisconnected() {
        listener?.onHostDisconnected()
        leaveLobby()
    }

    // Broadcasts the current connectedPlayers list to all connected clients (Host only).
    private fun broadcastPlayerList() {
        if (isHost) {
            val message = LobbyMessage.create(MessageType.PLAYER_LIST_SYNC, connectedPlayers)
            lobbyManager.broadcastPayload(message)
        }
    }

    // =========================================================================
    // 5. SONG SYNCHRONIZATION & SELECTION
    // =========================================================================

    // Synchronizes the local user's songs with the host (either updating local host songMap or sending via network)
    fun syncLocalSongsWithHost() {
        val localSongs = synchronized(CurrentUser.userSongs) {
            CurrentUser.userSongs.toList()
        }
        val me = localPlayer ?: return

        if (isHost) {
            addPlayerSongs(me, localSongs)
        } else {
            val unsentSongs = localSongs.filter { !sentSongIds.contains(it.spotifyId) }
            if (unsentSongs.isEmpty()) return

            val hostEndpoint = lobbyManager.hostEndpointId ?: return

            // Chunk unsent songs into batches of 100 max per payload
            unsentSongs.chunked(100).forEach { songChunk ->
                Log.i(TAG, "Client transmitting batch of ${songChunk.size} songs to host ($hostEndpoint)...")
                val message = LobbyMessage.create(MessageType.PLAYER_SONGS_SYNC, songChunk)
                lobbyManager.sendPayload(hostEndpoint, message)
                songChunk.forEach { sentSongIds.add(it.spotifyId) }
            }
        }
    }

    // Adds a batch of songs associated with a player to the host's songMap
    fun addPlayerSongs(player: Player, songs: List<Song>) {
        if (!isHost) return

        for (song in songs) {
            val playerList = songMap.getOrPut(song) { CopyOnWriteArrayList() }
            if (playerList.none { it.endpointID == player.endpointID }) {
                playerList.add(player)
            }
        }
        Log.d(TAG, "Host songMap updated. Total unique tracks in pool: ${songMap.size}")
    }

    // Selects a random song from the songMap pool.
    // Avoids playing duplicates by tracking played songs. If all songs in the pool have been played,
    // resets the played songs pool and picks again.
    fun selectRandomSong(): Song {
        var availableSongs = songMap.keys.filter { !playedSongs.contains(it) }
        if (availableSongs.isEmpty()) {
            playedSongs.clear()
            availableSongs = songMap.keys.toList()
        }
        val selectedSong = availableSongs.random()
        playedSongs.add(selectedSong)
        return selectedSong
    }

    // =========================================================================
    // 6. GAME FLOW & ROUND EXECUTION
    // =========================================================================

    // Triggers starting the game.
    // If called by host, validates song pool, connects Spotify Remote, and broadcasts START_GAME.
    fun startGame(context: Context) {
        if (isHost) {
            if (connectedPlayers.size < 2) {
                notifyStatusMessage("Cannot start game: Not enough players")
                return
            }
            if (songMap.isEmpty()) {
                notifyStatusMessage("Cannot start game: No song data")
                return
            }
            val remoteConnected = SpotifyRemoteManager.connect(context)
            if (!remoteConnected) {
                notifyStatusMessage("Couldn't connect to Spotify Remote... No playback will be available")
            }
            val message = LobbyMessage.create(MessageType.START_GAME)
            lobbyManager.broadcastPayload(message)
            handleGameStarted()

            // Start the first round automatically when the game begins
            startNewRound()
        }
    }

    // Called when the game is started (either by host locally or via network message on client).
    fun handleGameStarted() {
        gameStarted = true
        listener?.onGameStarted()
    }

    // Called by the Host device to select a song, begin audio playback,
    // construct the round payload, broadcast it to all clients, and update host state.
    fun startNewRound() {
        // Only the host should initiate new rounds
        if (!isHost) return

        // Select a random song from the song pool using the helper method
        val selectedSong = selectRandomSong()

        // Start audio playback via Spotify Remote Manager
        SpotifyRemoteManager.playTrack(selectedSong.spotifyId)

        // Compute next round number and assemble round payload
        nextRoundNumber++
        val payload = RoundStartPayload(
            roundNumber = nextRoundNumber,
            song = selectedSong,
            eligiblePlayers = connectedPlayers.toList()
        )

        // Broadcast the ROUND_START network message to all connected client devices
        val message = LobbyMessage.create(MessageType.ROUND_START, payload)
        lobbyManager.broadcastPayload(message)

        // Update local host game data and UI listener
        handleRoundStart(payload)
    }

    // Called when a round start payload is received (via client network callback or host local start).
    // Updates backend data references and triggers the UI listener ONLY IF the game has officially started.
    fun handleRoundStart(payload: RoundStartPayload) {
        // Set backend round state
        currentRoundPayload = payload
        currentSong = payload.song

        // Only update UI if the game has already started on this device.
        // Guards against race conditions where ROUND_START arrives before the client opens GamePlayActivity.
        if (gameStarted) {
            listener?.onNewRound(payload)
        }
    }

    // Called once after GamePlayActivity initializes to check if the round start payload was already received.
    // Resolves edge cases where the round start message arrives slightly before the game start navigation completes.
    fun checkIfRoundStarted() {
        val payload = currentRoundPayload
        if (payload != null && gameStarted) {
            listener?.onNewRound(payload)
        }
    }

    // =========================================================================
    // 7. VOTING & ROUND MANAGEMENT
    // =========================================================================

    // Host-side stub: Called when host receives SUBMIT_VOTE message from client or local submission
    fun registerVote(voterEndpointId: String, votedForEndpointIds: List<String>) {
        Log.d(TAG, "registerVote stub called for voter $voterEndpointId with votes for $votedForEndpointIds")
    }

    // Client-side stub: Called when client receives ACKNOWLEDGE_VOTE message from host
    fun handleAcknowledgeVote(ackPayload: VoteAckPayload) {
        Log.d(TAG, "handleAcknowledgeVote stub called for voter ${ackPayload.voterEndpointId} with votes for ${ackPayload.votedForEndpointIds}")
    }

    // =========================================================================
    // 8. UI NOTIFICATIONS & CALLBACKS
    // =========================================================================

    // Sends a status or info message to the UI listener.
    fun notifyStatusMessage(message: String) {
        listener?.onStatusMessage(message)
    }

    // Helper to notify the UI listener that the connected players list has been updated.
    private fun notifyPlayersUpdated() {
        listener?.onPlayersUpdated(connectedPlayers)
    }
}
