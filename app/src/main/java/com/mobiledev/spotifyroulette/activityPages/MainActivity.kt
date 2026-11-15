package com.mobiledev.spotifyroulette.activityPages

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.mobiledev.spotifyroulette.R
import com.mobiledev.spotifyroulette.spotify.SpotifyAuthManager
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Attempt to auto log in if the user previously logged in before and the session is not expired
        lifecycleScope.launch {
            if (SpotifyAuthManager.tryAutoLogin(this@MainActivity)) {
                Log.i(TAG, "Auto login successful")
                val intent = Intent(this@MainActivity, HomeScreenActivity::class.java)
                startActivity(intent)
                finish()
            }
        }

        // When the login button is clicked, hand off to the auth manager
        findViewById<Button>(R.id.loginButton).setOnClickListener {
            SpotifyAuthManager.startLogin(this)
        }
    }

    // Spotify auth will return here since the auth request originated from this activity
    override fun onActivityResult(requestCode: Int, resultCode: Int, intent: Intent?) {
        super.onActivityResult(requestCode, resultCode, intent)

        // Call the Spotify auth manager to process the results
        when (SpotifyAuthManager.handleResult(this, requestCode, resultCode, intent)) {
            SpotifyAuthManager.AuthResult.SUCCESS -> {
                Log.i(TAG, "Received success from SpotifyAuthManager")
                val intent = Intent(this, HomeScreenActivity::class.java)
                startActivity(intent)
                finish()
            }
            SpotifyAuthManager.AuthResult.ERROR -> {
                Log.d(TAG, "Received error from SpotifyAuthManager")
                Toast.makeText(this, "Login failed, please try again later.", Toast.LENGTH_LONG).show()
            }
            SpotifyAuthManager.AuthResult.EMPTY -> { // User likely cancelled login
                Log.d(TAG, "Received empty state from SpotifyAuthManager")
            }
        }
    }

    override fun onStart() {
        super.onStart()
    }

    override fun onStop() {
        super.onStop()
    }

    companion object {
        private const val TAG = "MainActivity"
    }
}