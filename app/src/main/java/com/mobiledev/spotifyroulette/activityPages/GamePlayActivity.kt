package com.mobiledev.spotifyroulette.activityPages

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.mobiledev.spotifyroulette.R

class GamePlayActivity : AppCompatActivity() {

    private lateinit var containerLoading: View
    private lateinit var containerVoting: View
    private lateinit var containerRoundResults: View
    private lateinit var containerGameOver: View

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_gameplay)

        containerLoading = findViewById(R.id.containerLoading)
        containerVoting = findViewById(R.id.containerVoting)
        containerRoundResults = findViewById(R.id.containerRoundResults)
        containerGameOver = findViewById(R.id.containerGameOver)

        showLoadingState()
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
}
