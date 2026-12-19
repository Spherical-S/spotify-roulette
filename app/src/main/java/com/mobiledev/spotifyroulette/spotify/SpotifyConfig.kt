package com.mobiledev.spotifyroulette.spotify

import com.mobiledev.spotifyroulette.BuildConfig

// Specify constants that are used with Spotify related logic
object SpotifyConfig {
    const val CLIENT_ID: String = BuildConfig.SPOTIFY_CLIENT_ID
    const val REDIRECT_URI: String = BuildConfig.SPOTIFY_REDIRECT_URI
    const val CLIENT_SECRET: String = BuildConfig.SPOTIFY_CLIENT_SECRET

    val SCOPES = arrayOf(
        "app-remote-control",
        "user-read-private",
        "user-library-read",
        "user-top-read",
        "playlist-read-private",
        "playlist-read-collaborative",
    )
    const val AUTH_REQUEST_CODE = 1337
}