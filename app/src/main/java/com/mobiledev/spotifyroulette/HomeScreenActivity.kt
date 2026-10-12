package com.mobiledev.spotifyroulette

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

import android.util.Log;
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import com.mobiledev.spotifyroulette.spotify.CurrentUser
import com.mobiledev.spotifyroulette.spotify.SpotifyAuthManager

class HomeScreenActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.home_screen)

        val userName = CurrentUser.displayName ?: "Unknown"
        findViewById<TextView>(R.id.userNameText).text =
            getString(R.string.logged_in_as, userName)
    }

    companion object {
        private const val TAG = "HomeScreen"
    }
}