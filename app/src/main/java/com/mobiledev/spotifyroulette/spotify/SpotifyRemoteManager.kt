package com.mobiledev.spotifyroulette.spotify

import android.content.Context
import android.util.Log
import com.spotify.android.appremote.api.ConnectionParams
import com.spotify.android.appremote.api.Connector
import com.spotify.android.appremote.api.SpotifyAppRemote
import com.spotify.protocol.client.Subscription
import com.spotify.protocol.types.PlayerState

// Object for handling Spotify App Remote.
// Keyword "object" instead of "class" makes this a singleton. There will only be one
// SpotifyRemoteManager in the entire app.
object SpotifyRemoteManager {
    private const val TAG = "SpotifyRemote"

    // The actual remote object that is connected to the app
    private var spotifyAppRemote: SpotifyAppRemote? = null

    // Holds a pending track URI to play once connection completes asynchronously
    private var pendingTrackUri: String? = null

    // Holds an active subscription listening for player state to seek to halfway point
    private var seekSubscription: Subscription<PlayerState>? = null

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

                // Play any track that was queued while Spotify was connecting
                pendingTrackUri?.let { uri ->
                    playTrack(uri)
                    Log.d(TAG, "Playing queued track on connect: $uri")
                    pendingTrackUri = null
                }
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

    // Plays a track given its Spotify track ID or full URI via Spotify App Remote
    fun playTrack(spotifyTrackId: String) {
        val uri = if (spotifyTrackId.startsWith("spotify:track:")) {
            spotifyTrackId
        } else {
            "spotify:track:$spotifyTrackId"
        }

        val remote = spotifyAppRemote
        if (remote != null && remote.isConnected) {
            seekSubscription?.cancel()
            seekSubscription = null

            remote.playerApi.play(uri)
            Log.d(TAG, "Playing track: $uri")

            seekSubscription = remote.playerApi.subscribeToPlayerState()?.setEventCallback { playerState ->
                val track = playerState?.track
                if (track != null && track.uri == uri) {
                    val duration = track.duration
                    if (duration > 0) {
                        val halfwayPosition = duration / 2
                        remote.playerApi.seekTo(halfwayPosition)
                        Log.d(TAG, "Seeked track $uri to halfway point ($halfwayPosition ms)")
                    }
                    seekSubscription?.cancel()
                    seekSubscription = null
                }
            }
        } else {
            Log.d(TAG, "SpotifyAppRemote is connecting... Queueing track $uri for playback on connect")
            pendingTrackUri = uri
        }
    }

    // Pauses playback via Spotify App Remote
    fun pauseTrack() {
        val remote = spotifyAppRemote
        if (remote != null && remote.isConnected) {
            remote.playerApi.pause()
            Log.d(TAG, "Paused track playback")
        }
    }

    fun disconnect() {
        seekSubscription?.cancel()
        seekSubscription = null
        spotifyAppRemote?.let {
            SpotifyAppRemote.disconnect(it)
        }
        spotifyAppRemote = null
    }
}