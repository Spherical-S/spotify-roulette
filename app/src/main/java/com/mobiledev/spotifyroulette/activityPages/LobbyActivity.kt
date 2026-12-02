package com.mobiledev.spotifyroulette.activityPages

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import com.mobiledev.spotifyroulette.R
import com.mobiledev.spotifyroulette.adapter.PlayerAdapter
import com.mobiledev.spotifyroulette.network.GameManager
import com.mobiledev.spotifyroulette.network.GameManagerListener
import com.mobiledev.spotifyroulette.network.model.Player
import com.mobiledev.spotifyroulette.network.model.RoundStartPayload

class LobbyActivity : AppCompatActivity(), GameManagerListener {

    private lateinit var playerRecycler: RecyclerView
    private lateinit var playerAdapter: PlayerAdapter
    private lateinit var playerCountText: TextView
    private lateinit var btnStartGame: Button
    private lateinit var btnLeaveLobby: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lobby)

        // Initialize GameManager and register this activity as the UI listener
        GameManager.init(this)
        GameManager.listener = this

        val isHost = intent.getBooleanExtra(EXTRA_IS_HOST, false)

        playerRecycler = findViewById(R.id.playerRecycler)
        playerAdapter = PlayerAdapter()
        playerRecycler.adapter = playerAdapter

        playerCountText = findViewById(R.id.playerCountText)
        btnStartGame = findViewById(R.id.btnStartGame)
        btnLeaveLobby = findViewById(R.id.btnLeaveLobby)

        if (isHost) {
            btnStartGame.text = getString(R.string.start_game)
            btnStartGame.isEnabled = true
            btnStartGame.alpha = 1.0f

            GameManager.startHosting()
        } else {
            btnStartGame.text = getString(R.string.waiting_for_host)
            btnStartGame.isEnabled = false
            btnStartGame.alpha = 0.5f

            Toast.makeText(this, "Searching for Lobby...", Toast.LENGTH_SHORT).show()
            GameManager.startJoining()
        }

        btnLeaveLobby.setOnClickListener {
            leaveLobby()
        }

        btnStartGame.setOnClickListener {
            if (GameManager.isHost) {
                GameManager.startGame(this)
            }
        }
    }

    // Called whenever the list of connected players changes in GameManager.
    // Updates the RecyclerView adapter and the player count header text.
    override fun onPlayersUpdated(players: List<Player>) {
        runOnUiThread {
            playerAdapter.updatePlayers(players)
            playerCountText.text = getString(R.string.connected_players, players.size)
        }
    }

    // Called when GameManager wants to display a Toast
    override fun onStatusMessage(message: String) {
        runOnUiThread {
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        }
    }

    // Called when the host closes the lobby or disconnects.
    // Notifies the user and navigates back to the home screen.
    override fun onHostDisconnected() {
        runOnUiThread {
            Toast.makeText(this, "Host left the lobby", Toast.LENGTH_SHORT).show()
            finishLobbyActivity()
        }
    }

    // Called when the host triggers starting the game
    override fun onGameStarted() {
        runOnUiThread {
            val intent = Intent(this, GamePlayActivity::class.java)
            startActivity(intent)
            finish()
        }
    }

    override fun onNewRound(payload: RoundStartPayload) {
        // Handled inside GamePlayActivity once gameplay begins
    }

    private fun leaveLobby() {
        GameManager.leaveLobby()
        finishLobbyActivity()
    }

    private fun finishLobbyActivity() {
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (GameManager.listener == this) {
            GameManager.listener = null
        }
    }

    companion object {
        const val EXTRA_IS_HOST = "IS_HOST"
    }
}
