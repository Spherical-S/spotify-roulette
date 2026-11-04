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
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsStatusCodes
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.mobiledev.spotifyroulette.R
import com.mobiledev.spotifyroulette.network.LobbyManager
import com.mobiledev.spotifyroulette.spotify.CurrentUser
import com.mobiledev.spotifyroulette.spotify.SpotifyAuthManager

class HomeScreenActivity : AppCompatActivity() {

    private lateinit var lobbyManager: LobbyManager
    //private val STRATEGY = Strategy.P2P_STAR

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
        Build.VERSION.SDK_INT >= 33 -> arrayOf(
            Manifest.permission.BLUETOOTH_ADVERTISE,
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.NEARBY_WIFI_DEVICES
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

        lobbyManager = LobbyManager(this)

        val userName = CurrentUser.displayName ?: "Unknown"
        findViewById<TextView>(R.id.userNameText).text =
            getString(R.string.logged_in_as, userName)

        findViewById<Button>(R.id.logoutButton).setOnClickListener {
            Log.i(TAG, "Starting log out process")
            SpotifyAuthManager.logout(this)
            lobbyManager.stopAdvertising()
            lobbyManager.stopDiscovery()
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
            finish()
        }

        findViewById<Button>(R.id.btnHostLobby).setOnClickListener {
            withNearbyPermissions {
                lobbyManager.startAdvertising(connectionLifecycleCallback)
                Toast.makeText(this, "Hosting lobby... Waiting for players", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<Button>(R.id.btnJoinLobby).setOnClickListener {
            withNearbyPermissions {
                lobbyManager.startDiscovery(endpointDiscoveryCallback)
                Toast.makeText(this, "Searching for lobbies...", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val connectionLifecycleCallback = object : ConnectionLifecycleCallback(){
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            AlertDialog.Builder(this@HomeScreenActivity)
                .setTitle("Accept connection to ${info.endpointName}")
                .setMessage("Confirm the code matches on both devices: ${info.authenticationDigits}")
                .setPositiveButton("Accept") { _, _ ->
                    Nearby.getConnectionsClient(this@HomeScreenActivity)
                        .acceptConnection(endpointId, payloadCallBack)
                }.setNegativeButton(android.R.string.cancel) { _, _ ->
                    Nearby.getConnectionsClient(this@HomeScreenActivity)
                        .rejectConnection(endpointId)
                }.show()
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            when(result.status.statusCode){
                ConnectionsStatusCodes.STATUS_OK -> {
                    Toast.makeText(this@HomeScreenActivity, "Connected!", Toast.LENGTH_SHORT).show()
                }

                ConnectionsStatusCodes.STATUS_CONNECTION_REJECTED -> {
                    Toast.makeText(this@HomeScreenActivity, "Connection rejected", Toast.LENGTH_SHORT).show()
                }

                ConnectionsStatusCodes.STATUS_ERROR -> {
                    Log.e(TAG, "Connection broke before acceptance")
                }
            }
        }

        override fun onDisconnected(endpointId: String) {
            Toast.makeText(this@HomeScreenActivity, "Disconnected", Toast.LENGTH_SHORT).show()
            TODO("Not yet implemented")
        }
    }

    private val payloadCallBack = object : PayloadCallback(){
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            TODO("Not yet implemented")
        }

        override fun onPayloadTransferUpdate(endpointId : String, update: PayloadTransferUpdate) {
            TODO("Not yet implemented")
        }
    }

    private val endpointDiscoveryCallback = object : EndpointDiscoveryCallback(){
        override fun onEndpointFound(endpointId : String, info: DiscoveredEndpointInfo) {
            Log.d(TAG, "Found endpoint: ${info.endpointName}")
            Nearby.getConnectionsClient(this@HomeScreenActivity)
                .requestConnection(Build.MODEL, endpointId, connectionLifecycleCallback)
        }

        override fun onEndpointLost(endpointId: String) {
            Log.d(TAG, "Endpoint lost: $endpointId")
        }
    }

    companion object {
        private const val TAG = "HomeScreen"
    }
}