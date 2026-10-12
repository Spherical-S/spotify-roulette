package com.mobiledev.spotifyroulette

// Specify constants that are used with Spotify related logic
object SpotifyConfig {
    const val CLIENT_ID = "982aa5ce43a04afe8d516ff4398a9fea"
    const val REDIRECT_URI = "com.mobiledev.spotifyroulette://callback"

    val SCOPES = arrayOf("streaming", "app-remote-control")
    const val AUTH_REQUEST_CODE = 1337
}