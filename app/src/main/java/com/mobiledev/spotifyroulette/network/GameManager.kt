package com.mobiledev.spotifyroulette.network

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.mobiledev.spotifyroulette.network.model.GameOverPayload
import com.mobiledev.spotifyroulette.network.model.LobbyMessage
import com.mobiledev.spotifyroulette.network.model.MessageType
import com.mobiledev.spotifyroulette.network.model.Player
import com.mobiledev.spotifyroulette.network.model.PlayerScore
import com.mobiledev.spotifyroulette.network.model.RoundResultsPayload
import com.mobiledev.spotifyroulette.network.model.RoundStartPayload
import com.mobiledev.spotifyroulette.network.model.VoteAckPayload
import com.mobiledev.spotifyroulette.network.model.VotePayload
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

    // Called when a vote is acknowledged by host, confirming the list of players voted for
    fun onAcknowledgeVote(votedForPlayers: List<Player>) {}

    // Called when a round ends, providing round results payload
    fun onRoundEnd(payload: RoundResultsPayload) {}

    // Called when the game ends, providing game over payload
    fun onGameOver(payload: GameOverPayload) {}
}

// Centralized singleton manager controlling the overall state of the game
object GameManager {

    // =========================================================================
    // 1. CONSTANTS & SERVICE DEPENDENCIES
    // =========================================================================

    private const val TAG = "GameManager"
    const val WINNING_SCORE = 50
    const val POINTS_CORRECT_GUESS = 3
    const val POINTS_INCORRECT_GUESS = -1
    const val ROUND_TIMER_DURATION_MS = 30_000L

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

    // Round timer handler
    private val roundTimerHandler = Handler(Looper.getMainLooper())

    // Round timer runnable
    private var roundTimerRunnable: Runnable? = null

    // --- Voting & Points State ---

    // Key: Player, Value: VotingData (list of players this voter guessed, points earned in the current round)
    val currentRoundRegisteredVotes: ConcurrentHashMap<Player, VotingData> = ConcurrentHashMap()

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

    // Cancels any running 30-second round timer callback
    private fun cancelRoundTimer() {
        roundTimerRunnable?.let { roundTimerHandler.removeCallbacks(it) }
        roundTimerRunnable = null
    }

    // Resets round-specific voting data when a new round begins
    fun resetRoundState() {
        cancelRoundTimer()
        currentRoundRegisteredVotes.clear()
    }

    // Resets cumulative game state when restarting the game with the same players
    fun resetGameState() {
        resetRoundState()
        for (i in connectedPlayers.indices) {
            connectedPlayers[i] = connectedPlayers[i].copy(score = 0)
        }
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

        val player = Player(
            endpointID = "HOST_LOCAL",
            displayName = localDisplayName,
            profilePicUrl = CurrentUser.profilePicUrl,
            isHost = true
        )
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

        val player = Player(
            endpointID = "CLIENT_LOCAL",
            displayName = localDisplayName,
            profilePicUrl = CurrentUser.profilePicUrl,
            isHost = false
        )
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
    // Removes the player and their song associations, cleans up round votes, and broadcasts the updated list to remaining clients.
    fun removePlayerByEndpointId(endpointId: String) {
        connectedPlayers.removeAll { it.endpointID == endpointId }
        currentRoundRegisteredVotes.keys.removeAll { it.endpointID == endpointId }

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

        // if only 1 player remains (the host), disband the game session
        if (connectedPlayers.size < 2) {
            Log.i(TAG, "Only 1 player remaining in active game. Disbanding game session...")
            notifyStatusMessage("Not enough players remaining. Disbanding game.")
            handleHostDisconnected()
            return
        }

        // Check if remaining connected players have all voted to avoid softlocking active round
        if (gameStarted) {
            checkRoundCompletion()
        }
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

    // Selects a random song, randomizing equally between shared songs (> 1 owner)
    // and solo songs (1 owner) among available unplayed tracks.
    fun selectRandomSong(): Song {
        // If all songs have been played, reset the played songs pool
        var unplayed = songMap.keys.filter { !playedSongs.contains(it) }
        if (unplayed.isEmpty()) {
            playedSongs.clear()
            unplayed = songMap.keys.toList()
        }

        // Separate unplayed songs into shared (> 1 owner) and solo (1 owner)
        val sharedSongs = unplayed.filter { (songMap[it]?.size ?: 0) > 1 }
        val soloSongs = unplayed.filter { (songMap[it]?.size ?: 0) == 1 }

        // Randomly choose between shared and solo categories if both have songs available
        val chosenPool = when {
            sharedSongs.isNotEmpty() && soloSongs.isNotEmpty() -> {
                listOf(sharedSongs, soloSongs).random()
            }
            sharedSongs.isNotEmpty() -> sharedSongs
            else -> soloSongs
        }

        val selectedSong = chosenPool.random()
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
            lobbyManager.stopAdvertising()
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
        gameStarted = true
        resetRoundState()

        // Set backend round state
        currentRoundPayload = payload
        currentSong = payload.song

        // Start 30-second host timer for the round
        if (isHost) {
            cancelRoundTimer()
            val roundNumber = payload.roundNumber
            roundTimerRunnable = Runnable {
                if (isHost && gameStarted && currentRoundPayload?.roundNumber == roundNumber) {
                    Log.i(TAG, "Round timer (30s) expired for round $roundNumber. Forcing endRound().")
                    endRound()
                }
            }
            roundTimerHandler.postDelayed(roundTimerRunnable!!, ROUND_TIMER_DURATION_MS)
            Log.i(TAG, "Started 30-second round timer for round $roundNumber")
        }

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

    // Initiates a vote request from the local user (Host or Client) for a list of selected players.
    fun requestVote(votedForPlayers: List<Player>) {
        val me = localPlayer ?: return
        val votedForEndpointIds = votedForPlayers.map { it.endpointID }

        if (isHost) {
            // Host processes vote locally without network transmission
            registerVote(me.endpointID, votedForEndpointIds)
        } else {
            // Client transmits SUBMIT_VOTE message to the host
            val hostEndpoint = lobbyManager.hostEndpointId ?: return
            val payload = VotePayload(voterEndpointId = me.endpointID, votedForEndpointIds = votedForEndpointIds)
            val message = LobbyMessage.create(MessageType.SUBMIT_VOTE, payload)
            lobbyManager.sendPayload(hostEndpoint, message)
        }
    }

    // Called on the Host device when a vote request is received (from client or local host).
    // Validates voter, calculates guess score & speed bonus, stores vote, updates cumulative scores,
    // sends acknowledgement to voter, and triggers endRound() if all players have voted.
    @Synchronized
    fun registerVote(voterEndpointId: String, votedForEndpointIds: List<String>) {
        if (!isHost) return

        val voter = connectedPlayers.find { it.endpointID == voterEndpointId }
        if (voter == null) {
            Log.d(TAG, "registerVote ignored: unknown voter endpoint ID '$voterEndpointId'")
            return
        }

        // Ignore duplicate votes from the same player in the current round
        if (currentRoundRegisteredVotes.keys.any { it.endpointID == voterEndpointId }) {
            Log.d(TAG, "Duplicate vote ignored for player '${voter.displayName}'")
            return
        }

        // Voter sequence index before adding this vote (0 for 1st voter, 1 for 2nd voter, etc.)
        val voterSequenceIndex = currentRoundRegisteredVotes.size

        // Determine actual song owners
        val actualOwners = songMap[currentSong] ?: emptyList()
        val actualOwnerIds = actualOwners.map { it.endpointID }.toSet()

        // Calculate guess points (+3 for correct guess, -1 for incorrect guess)
        var guessPoints = 0
        var correctCount = 0
        for (votedId in votedForEndpointIds) {
            if (actualOwnerIds.contains(votedId)) {
                guessPoints += POINTS_CORRECT_GUESS
                correctCount++
            } else {
                guessPoints += POINTS_INCORRECT_GUESS
            }
        }

        // Speed bonus: based on connected players count and voter sequence (only if voter made at least 1 correct guess)
        val speedBonus = if (correctCount > 0) maxOf(0, connectedPlayers.size - 1 - voterSequenceIndex) else 0
        val totalRoundPoints = guessPoints + speedBonus

        // Map voted endpoint IDs to Player objects
        val votedForPlayers = connectedPlayers.filter { votedForEndpointIds.contains(it.endpointID) }

        // Store vote record using voter (Player) as key
        currentRoundRegisteredVotes[voter] = VotingData(votedFor = votedForPlayers, pointsEarned = totalRoundPoints)
        val playerIndex = connectedPlayers.indexOfFirst { it.endpointID == voterEndpointId }
        if (playerIndex != -1) {
            val newScore = maxOf(0, connectedPlayers[playerIndex].score + totalRoundPoints)
            val updatedPlayer = connectedPlayers[playerIndex].copy(score = newScore)
            connectedPlayers[playerIndex] = updatedPlayer
        }

        Log.i(TAG, "Registered vote for '${voter.displayName}' (sequence #$voterSequenceIndex): +$guessPoints guess pts, +$speedBonus speed bonus = $totalRoundPoints total round pts")

        // Construct acknowledgement payload
        val ackPayload = VoteAckPayload(voterEndpointId = voterEndpointId, votedForEndpointIds = votedForEndpointIds)

        // Send acknowledgement to voter
        if (voter.isHost) {
            handleAcknowledgeVote(ackPayload)
        } else {
            val ackMessage = LobbyMessage.create(MessageType.ACKNOWLEDGE_VOTE, ackPayload)
            lobbyManager.sendPayload(voterEndpointId, ackMessage)
        }

        // Check if all connected players have voted
        checkRoundCompletion()
    }

    // Helper to check if all connected players have voted, triggering end of round if complete
    private fun checkRoundCompletion() {
        if (gameStarted && connectedPlayers.isNotEmpty() && currentRoundRegisteredVotes.size >= connectedPlayers.size) {
            endRound()
        }
    }

    // Called on Host or Client when vote acknowledgement is confirmed.
    // Maps acknowledged endpoint IDs to Player objects and notifies the UI listener.
    fun handleAcknowledgeVote(ackPayload: VoteAckPayload) {
        val votedForPlayers = connectedPlayers.filter { ackPayload.votedForEndpointIds.contains(it.endpointID) }
        Log.i(TAG, "Vote acknowledged. Confirmed voted players: ${votedForPlayers.map { it.displayName }}")
        listener?.onAcknowledgeVote(votedForPlayers)
    }

    // Triggers end of round handling on the host.
    fun endRound() {
        if (!isHost) return

        cancelRoundTimer()

        val song = currentSong ?: return
        val correctOwners = songMap[song] ?: emptyList()

        Log.i(TAG, "endRound() triggered for round $nextRoundNumber. Correct owners: ${correctOwners.map { it.displayName }}")

        val playerScores = connectedPlayers.map { player ->
            val votingData = currentRoundRegisteredVotes.entries.find { it.key.endpointID == player.endpointID }?.value
            PlayerScore(
                player = player,
                votedFor = votingData?.votedFor ?: emptyList(),
                scoreDelta = votingData?.pointsEarned ?: 0,
                totalScore = player.score
            )
        }

        val payload = RoundResultsPayload(
            roundNumber = nextRoundNumber,
            song = song,
            correctOwners = correctOwners,
            playerScores = playerScores
        )

        val message = LobbyMessage.create(MessageType.ROUND_RESULTS, payload)
        lobbyManager.broadcastPayload(message)

        handleEndRound(payload)
    }

    // Called when a round results payload is received (via client network callback or host local end).
    fun handleEndRound(payload: RoundResultsPayload) {
        Log.i(TAG, "handleEndRound() received for round ${payload.roundNumber}")
        listener?.onRoundEnd(payload)
    }

    // Called after round results display to either advance to the next round or end the game.
    fun nextRoundOrEnd() {
        if (!isHost) return

        val sortedPlayers = connectedPlayers.sortedByDescending { it.score }
        val topPlayer = sortedPlayers.firstOrNull()
        val secondPlayer = sortedPlayers.getOrNull(1)

        val isGameOver = topPlayer != null &&
                topPlayer.score >= WINNING_SCORE &&
                (secondPlayer == null || topPlayer.score > secondPlayer.score)

        Log.i(TAG, "nextRoundOrEnd() checked. isGameOver = $isGameOver. Top player: ${topPlayer?.displayName} (${topPlayer?.score} pts)")

        if (isGameOver) {
            val payload = GameOverPayload(
                winner = topPlayer,
                finalStandings = sortedPlayers
            )
            val message = LobbyMessage.create(MessageType.GAME_OVER, payload)
            lobbyManager.broadcastPayload(message)
            handleGameOver(payload)
        } else {
            startNewRound()
        }
    }

    // Called when a game over payload is received (via client network callback or host local finish).
    fun handleGameOver(payload: GameOverPayload) {
        Log.i(TAG, "handleGameOver() received! Winner: ${payload.winner.displayName}")
        gameStarted = false
        resetRoundState()
        listener?.onGameOver(payload)
    }

    // Called by the host to restart the game with the same connected players.
    fun playAgain() {
        if (!isHost) return

        Log.i(TAG, "playAgain() requested by host.")

        if (connectedPlayers.size < 2) {
            notifyStatusMessage("Cannot play again: Not enough players")
            return
        }

        resetGameState()
        startNewRound()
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