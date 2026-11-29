package com.mobiledev.spotifyroulette.activityPages

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.mobiledev.spotifyroulette.R
import com.mobiledev.spotifyroulette.spotify.CurrentUser
import com.mobiledev.spotifyroulette.spotify.SpotifyAuthManager

class HomeScreenActivity : AppCompatActivity() {
    private var pendingAction: (() -> Unit)? = null

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        results ->
            if (results.values.all { it }) {
                pendingAction?.invoke()
            }else{
                Toast.makeText(this, "Nearby permissions are required to play", Toast.LENGTH_LONG).show()
            }
            pendingAction = null
        }

    private fun requiredPermissions(): Array<String> = when {
        Build.VERSION.SDK_INT >= 37 -> arrayOf(
            Manifest.permission.BLUETOOTH_ADVERTISE,
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.NEARBY_WIFI_DEVICES,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            "android.permission.ACCESS_LOCAL_NETWORK" // Required for API 37+
        )
        Build.VERSION.SDK_INT >= 33 -> arrayOf(
            Manifest.permission.BLUETOOTH_ADVERTISE,
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.NEARBY_WIFI_DEVICES,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        Build.VERSION.SDK_INT >= 31 -> arrayOf(
            Manifest.permission.BLUETOOTH_ADVERTISE,
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        else -> arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    }

    private fun withNearbyPermissions(action: () -> Unit){
        val missing = requiredPermissions().filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if(missing.isEmpty()){
            action()
        }else{
            pendingAction = action
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.home_screen)

        val userName = CurrentUser.displayName ?: "Unknown"
        findViewById<TextView>(R.id.userNameText).text =
            getString(R.string.logged_in_as, userName)

        findViewById<Button>(R.id.btnHowToPlay).setOnClickListener {
            val intent = Intent(this, GameInstructionsActivity::class.java)
            startActivity(intent)
        }

        findViewById<Button>(R.id.logoutButton).setOnClickListener {
            Log.i(TAG, "Starting log out process")
            SpotifyAuthManager.logout(this)
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
            finish()
        }

        // When host button is pressed, LobbyActivity is started and isHost = true
        findViewById<Button>(R.id.btnHostLobby).setOnClickListener {

            if(CurrentUser.isPremium != true){
                Toast.makeText(this, "You must be a Spotify Premium user to host a lobby", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            withNearbyPermissions {

                val intent = Intent(this, LobbyActivity::class.java).apply {
                    putExtra(LobbyActivity.EXTRA_IS_HOST, true)
                }
                startActivity(intent)
            }
        }

        // When join button is pressed, start discovery and LobbyActivity is started and isHost = false
        findViewById<Button>(R.id.btnJoinLobby).setOnClickListener {
            withNearbyPermissions {
                val intent = Intent(this, LobbyActivity::class.java).apply {
                    putExtra(LobbyActivity.EXTRA_IS_HOST, false)
                }
                startActivity(intent)
            }
        }
    }

    companion object {
        private const val TAG = "HomeScreen"
    }
}