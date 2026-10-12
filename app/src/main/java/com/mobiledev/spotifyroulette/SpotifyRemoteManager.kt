package com.mobiledev.spotifyroulette

import android.app.Activity
import android.content.Context
import android.util.Log
import com.spotify.android.appremote.api.ConnectionParams
import com.spotify.android.appremote.api.Connector
import com.spotify.android.appremote.api.SpotifyAppRemote

// Object for handling Spotify App Remote.
// Keyword "object" instead of "class" makes this a singleton. There will only be one
// SpotifyRemoteManager in the entire app.
object SpotifyRemoteManager {
    private const val TAG = "SpotifyRemote"

    // The actual remote object that is connected to the app
    private var spotifyAppRemote: SpotifyAppRemote? = null

    // Requests to connect to the users local Spotify app. Returns true if the connection
    // is successful or false if there was a failure
    fun connect(context: Context): Boolean {
        var result = true

        // Skip if we are already connected
        if (spotifyAppRemote?.isConnected == true) {
            return result
        }

        val connectionParams = ConnectionParams.Builder(SpotifyConfig.CLIENT_ID)
            .setRedirectUri(SpotifyConfig.REDIRECT_URI)
            .showAuthView(true)
            .build()

        SpotifyAppRemote.connect(context, connectionParams, object : Connector.ConnectionListener {
            override fun onConnected(appRemote: SpotifyAppRemote) {
                spotifyAppRemote = appRemote
                Log.d(TAG, "Connected to Spotify App Remote")
                result = true
            }

            // Most likely no app installed, or not logged in on the local Spotify app.
            override fun onFailure(throwable: Throwable) {
                Log.d(TAG, "Failed to connect to Spotify App Remote")
                Log.e(TAG, throwable.message, throwable)
                result = false
            }
        })

        return result
    }

    fun disconnect() {
        spotifyAppRemote?.let {
            SpotifyAppRemote.disconnect(it)
        }
        spotifyAppRemote = null
    }
}