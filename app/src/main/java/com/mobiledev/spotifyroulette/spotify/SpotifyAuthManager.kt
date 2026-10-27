package com.mobiledev.spotifyroulette.spotify

import android.app.Activity
import android.content.Intent
import android.util.Log
import com.spotify.sdk.android.auth.AuthorizationClient
import com.spotify.sdk.android.auth.AuthorizationRequest
import com.spotify.sdk.android.auth.AuthorizationResponse
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

// Object for handling Spotify authentication.
// Keyword "object" instead of "class" makes this a singleton. There will only be one
// SpotifyAuthManager in the entire app.
object SpotifyAuthManager : Authenticator {
    private const val TAG = "SpotifyAuth"

    // accessToken for API calls. private set makes it read only for external classes
    var accessToken: String? = null
        private set

    var refreshToken: String? = null
        private set

    var expiryTime: Int? = null
        private set

    var expiresAt: Long? = null
        private set

    var authCode: String? = null
        private set

    // Enum used to represent the three possible auth result states
    enum class AuthResult {
        SUCCESS, ERROR, EMPTY
    }

    fun isTokenExpired(): Boolean {
        val expiry = expiresAt ?: return true
        return System.currentTimeMillis() >= (expiry - 60_000)
    }

    // Automatically called on any 401 Unauthorized web API requests
    override fun authenticate(route: Route?, response: Response): Request? {
        // Prevent infinite retry loops
        if (response.priorResponse != null) {
            return null
        }

        synchronized(this) {
            val currentToken = accessToken
            val requestToken = response.request.header("Authorization")?.removePrefix("Bearer ")

            // If another thread already refreshed the token while this request was waiting
            if (currentToken != null && currentToken != requestToken) {
                return response.request.newBuilder()
                    .header("Authorization", "Bearer $currentToken")
                    .build()
            }

            val refreshed = runBlocking {
                refreshAccessToken()
            }

            if (refreshed) {
                val newToken = accessToken ?: return null
                return response.request.newBuilder()
                    .header("Authorization", "Bearer $newToken")
                    .build()
            } else {
                Log.d(TAG, "Failed to automatically refresh auth token!")
                logout()
                return null
            }
        }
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
                        val response = SpotifyWebClient.authService.getAccessTokenFromCode(
                            code = authCode!!,
                            redirectUri = SpotifyConfig.REDIRECT_URI
                        )

                        if (response.isSuccessful) {
                            val authData = response.body()
                            accessToken = authData?.accessToken
                            refreshToken = authData?.refreshToken
                            expiryTime = authData?.expiresIn
                            if (authData?.expiresIn != null) {
                                expiresAt = System.currentTimeMillis() + (expiryTime!! * 1000L)
                            }
                            exchangeSuccess = CurrentUser.populateData()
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

    suspend fun refreshAccessToken(): Boolean {
        val currentRefreshToken = refreshToken ?: return false
        try {
            val response = SpotifyWebClient.authService.getRefreshedAccessToken(
                refreshToken = currentRefreshToken
            )

            if (response.isSuccessful) {
                val authData = response.body()
                accessToken = authData?.accessToken
                expiryTime = authData?.expiresIn
                if (authData?.expiresIn != null) {
                    expiresAt = System.currentTimeMillis() + (authData.expiresIn * 1000L)
                }
                refreshToken = authData?.refreshToken ?: currentRefreshToken
                Log.i(TAG, "Successfully refreshed access token")
                return true
            }
            Log.e(TAG, "Failed to refresh token: ${response.code()}")
            return false

        } catch (e: Exception) {
            Log.e(TAG, "Error refreshing access token")
            Log.e(TAG, e.toString())
            return false
        }
    }

    // Clear the access token
    fun logout() {
        accessToken = null
        refreshToken = null
        expiryTime = null
        expiresAt = null
        authCode = null
        CurrentUser.clearLoggedInUserData()
    }
}