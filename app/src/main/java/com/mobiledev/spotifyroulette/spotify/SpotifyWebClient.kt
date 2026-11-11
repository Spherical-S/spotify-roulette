package com.mobiledev.spotifyroulette.spotify

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import kotlin.io.encoding.Base64

// Build a client for us to interact with the spotify web API with via SpotifyApiService
object SpotifyWebClient {

    private const val BASE_URL = "https://api.spotify.com"
    private const val AUTH_BASE_URL = "https://accounts.spotify.com"

    // Automatically attach the users access token to requests
    private val webInterceptor = Interceptor { chain ->
        val originalRequest = chain.request()

        val token = SpotifyAuthManager.accessToken

        val authenticatedRequest = originalRequest.newBuilder()
            .header("Authorization", "Bearer $token")
            .build()

        chain.proceed(authenticatedRequest)
    }

    // Automatically attach client ID and secret to auth requests
    private val authInterceptor = Interceptor { chain ->
        val originalRequest = chain.request()

        val authorizationRaw = SpotifyConfig.CLIENT_ID + ':' + SpotifyConfig.CLIENT_SECRET
        val encodedString = Base64.encode(authorizationRaw.encodeToByteArray())

        val authenticatedRequest = originalRequest.newBuilder()
            .header("Authorization", "Basic $encodedString")
            .header("content-type", "application/x-www-form-urlencoded")
            .build()

        chain.proceed(authenticatedRequest)
    }

    // Build the http clients
    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(webInterceptor)
        .authenticator(SpotifyAuthManager) // Automatically refresh auth token using SpotifyAuthManagers authenticate method
        .build()

    private val okHttpAuthClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .build()

    // Thread to SpotifyApiService
    val apiService: SpotifyApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SpotifyApiService::class.java)
    }

    val authService: SpotifyApiService by lazy {
        Retrofit.Builder()
            .baseUrl(AUTH_BASE_URL)
            .client(okHttpAuthClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SpotifyApiService::class.java)
    }
}