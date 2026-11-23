package com.mobiledev.spotifyroulette.spotify

// Specify constants that are used with Spotify related logic
object SpotifyConfig {
    const val CLIENT_ID = "982aa5ce43a04afe8d516ff4398a9fea"
    const val REDIRECT_URI = "com.mobiledev.spotifyroulette://callback"
    const val CLIENT_SECRET = "2c965c0800cc4e8891e69319c8cf306e" //shhh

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