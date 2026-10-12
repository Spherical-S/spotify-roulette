package com.mobiledev.spotifyroulette.spotify

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

// Build a client for us to interact with the spotify web API with via SpotifyApiService
object SpotifyWebClient {

    private const val BASE_URL = "https://api.spotify.com"

    // Automatically attach the users access token to requests
    private val authInterceptor = Interceptor { chain ->
        val originalRequest = chain.request()

        val token = SpotifyAuthManager.accessToken

        val authenticatedRequest = originalRequest.newBuilder()
            .header("Authorization", "Bearer $token")
            .build()

        chain.proceed(authenticatedRequest)
    }

    // Build the http client
    private val okHttpClient = OkHttpClient.Builder()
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
}