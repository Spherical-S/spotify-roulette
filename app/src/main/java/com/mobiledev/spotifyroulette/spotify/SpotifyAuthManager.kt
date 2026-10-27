package com.mobiledev.spotifyroulette.spotify

import android.app.Activity
import android.content.Intent
import android.util.Log
import com.spotify.sdk.android.auth.AuthorizationClient
import com.spotify.sdk.android.auth.AuthorizationRequest
import com.spotify.sdk.android.auth.AuthorizationResponse
import kotlinx.coroutines.runBlocking

// Object for handling Spotify authentication.
// Keyword "object" instead of "class" makes this a singleton. There will only be one
// SpotifyAuthManager in the entire app.
object SpotifyAuthManager {
    private const val TAG = "SpotifyAuth"

    // accessToken for API calls. private set makes it read only for external classes
    var accessToken: String? = null
        private set

    var refreshToken: String? = null
        private set

    var expiryTime: Int? = null
        private set

    var authCode: String? = null
        private set

    // Enum used to represent the three possible auth result states
    enum class AuthResult {
        SUCCESS, ERROR, EMPTY
    }

    // Open Spotify's auth activity, sends to either the Spotify app if installed or a web browser to log in
    // results are sent to the onActivityResult function in the passed activity
    fun startLogin(activity: Activity) {
        val request = AuthorizationRequest.Builder(
            SpotifyConfig.CLIENT_ID,
            AuthorizationResponse.Type.CODE,
            SpotifyConfig.REDIRECT_URI,
        ).setScopes(SpotifyConfig.SCOPES).setShowDialog(true).build()

        AuthorizationClient.openLoginActivity(activity, SpotifyConfig.AUTH_REQUEST_CODE, request)
    }

    // Caller lets the auth manager parse the results and set the access token, then returns the
    // state of the auth back to the caller
    fun handleResult(activity: Activity, requestCode: Int, resultCode: Int, intent: Intent?): AuthResult {
        var result = AuthResult.EMPTY

        if (requestCode == SpotifyConfig.AUTH_REQUEST_CODE) {
            val response = AuthorizationClient.getResponse(resultCode, intent)
            when (response.type) {
                AuthorizationResponse.Type.CODE -> {
                    authCode = response.code
                    Log.i(TAG, "Received auth code")
                    Log.d(TAG, "Code: $authCode")

                    var exchangeSuccess = true

                    // Fetch profile data to populate the current user object
                    // Need to block the thread and wait for this since its async
                    runBlocking {
                        val authData = SpotifyWebClient.authService.getAccessTokenFromCode()
                        accessToken = authData.accessToken
                        refreshToken = authData.refreshToken
                        expiryTime = authData.expiresIn

                        try {
                            CurrentUser.populateData()
                        } catch (e: Exception) {
                            Log.e(TAG, "Error populating user data")
                            exchangeSuccess = false
                        }
                    }

                    result = if (exchangeSuccess) AuthResult.SUCCESS else AuthResult.ERROR
                }
                AuthorizationResponse.Type.ERROR -> {
                    Log.d(TAG, "Auth error")
                    Log.e(TAG, response.error.toString())
                    result = AuthResult.ERROR
                }
                else -> { Log.d(TAG, "Auth returned empty") }
            }
        }

        return result
    }

    // Clear the access token
    fun logout() {
        accessToken = null
        refreshToken = null
        expiryTime = null
        authCode = null
        CurrentUser.clearLoggedInUserData()
    }
}