package com.mobiledev.spotifyroulette.activityPages

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.mobiledev.spotifyroulette.R
import com.mobiledev.spotifyroulette.network.GameManager
import com.mobiledev.spotifyroulette.network.GameManagerListener
import com.mobiledev.spotifyroulette.network.model.Player

class GamePlayActivity : AppCompatActivity(), GameManagerListener {

    private lateinit var containerLoading: View
    private lateinit var containerVoting: View
    private lateinit var containerRoundResults: View
    private lateinit var containerGameOver: View

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_gameplay)

        // Attach listener for GameManager updates during gameplay
        GameManager.listener = this

        containerLoading = findViewById(R.id.containerLoading)
        containerVoting = findViewById(R.id.containerVoting)
        containerRoundResults = findViewById(R.id.containerRoundResults)
        containerGameOver = findViewById(R.id.containerGameOver)

        showLoadingState()
        GameManager.checkIfRoundStarted()
    }

    override fun onPlayersUpdated(players: List<Player>) {
        // No-op for now; will be used when rendering player lists or standings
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
