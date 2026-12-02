package com.mobiledev.spotifyroulette.activityPages

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import com.mobiledev.spotifyroulette.R
import com.mobiledev.spotifyroulette.network.GameManager
import com.mobiledev.spotifyroulette.network.GameManagerListener
import com.mobiledev.spotifyroulette.network.model.Player
import com.mobiledev.spotifyroulette.network.model.RoundStartPayload
import coil.load
import com.mobiledev.spotifyroulette.adapter.PlayerVotingAdapter

class GamePlayActivity : AppCompatActivity(), GameManagerListener {

    private lateinit var containerLoading: View
    private lateinit var containerVoting: View
    private lateinit var containerRoundResults: View
    private lateinit var containerGameOver: View
    private lateinit var votingAdapter: PlayerVotingAdapter
    private lateinit var playerVotingRecycler: RecyclerView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_gameplay)

        // Attach listener for GameManager updates during gameplay
        GameManager.listener = this

        containerLoading = findViewById(R.id.containerLoading)
        containerVoting = findViewById(R.id.containerVoting)
        containerRoundResults = findViewById(R.id.containerRoundResults)
        containerGameOver = findViewById(R.id.containerGameOver)

        playerVotingRecycler = findViewById(R.id.playerVotingRecycler)
        votingAdapter = PlayerVotingAdapter { selected ->
            // Callback when user selects/unselects players
        }
        playerVotingRecycler.adapter = votingAdapter

        // Intercept back gesture / back button to cleanly leave the game lobby and pause audio
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                GameManager.leaveLobby()
                finish()
            }
        })

        // Leave game button listener
        findViewById<Button>(R.id.btnLeaveGame)?.setOnClickListener {
            GameManager.leaveLobby()
            finish()
        }

        showLoadingState()
        GameManager.checkIfRoundStarted()
    }

    override fun onPlayersUpdated(players: List<Player>) {
        runOnUiThread {
            votingAdapter.updatePlayers(players)
        }
    }

    override fun onStatusMessage(message: String) {
        runOnUiThread {
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onHostDisconnected() {
        runOnUiThread {
            Toast.makeText(this, "Host disconnected", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    // Listener callback fired when a new round payload is received
    override fun onNewRound(payload: RoundStartPayload) {
        runOnUiThread {
            showVotingState()

            // Update round header, song title, and artist using string formatting
            findViewById<TextView>(R.id.roundTitleText).text = getString(R.string.round_number, payload.roundNumber)
            findViewById<TextView>(R.id.songTitleText).text = payload.song.name
            findViewById<TextView>(R.id.songArtistText).text = payload.song.artist
            findViewById<ImageView>(R.id.albumArtImage).load(payload.song.imageUrl)
            votingAdapter.updatePlayers(GameManager.connectedPlayers)
        }
    }

    override fun onGameStarted() {
        // Already in GamePlayActivity
    }

    // Displays the loading screen container and hides all other game state containers
    fun showLoadingState() {
        containerLoading.visibility = View.VISIBLE
        containerVoting.visibility = View.GONE
        containerRoundResults.visibility = View.GONE
        containerGameOver.visibility = View.GONE
    }

    // Stub for showing the voting screen container in subsequent tickets
    fun showVotingState() {
        containerLoading.visibility = View.GONE
        containerVoting.visibility = View.VISIBLE
        containerRoundResults.visibility = View.GONE
        containerGameOver.visibility = View.GONE
    }

    // Stub for showing the round results container in subsequent tickets
    fun showRoundResultsState() {
        containerLoading.visibility = View.GONE
        containerVoting.visibility = View.GONE
        containerRoundResults.visibility = View.VISIBLE
        containerGameOver.visibility = View.GONE
    }

    // Stub for showing the game over container in subsequent tickets
    fun showGameOverState() {
        containerLoading.visibility = View.GONE
        containerVoting.visibility = View.GONE
        containerRoundResults.visibility = View.GONE
        containerGameOver.visibility = View.VISIBLE
    }

    override fun onDestroy() {
        super.onDestroy()
        if (GameManager.listener == this) {
            GameManager.listener = null
        }
    }
}