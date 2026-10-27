package com.mobiledev.spotifyroulette.spotify

import com.mobiledev.spotifyroulette.spotify.model.CurrentProfileResponse
import com.mobiledev.spotifyroulette.spotify.model.Token
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.Response

// Define all endpoints and match them to their corresponding response data model
interface SpotifyApiService {
    @FormUrlEncoded
    @POST("api/token")
    suspend fun getAccessTokenFromCode(
        @Field("grant_type") grantType: String = "authorization_code",
        @Field("code") code: String,
        @Field("redirect_uri") redirectUri: String
    ): Response<Token>

    @FormUrlEncoded
    @POST("api/token")
    suspend fun getRefreshedAccessToken(
        @Field("grant_type") grantType: String = "refresh_token",
        @Field("refresh_token") refreshToken: String
    ): Response<Token>

    @GET("v1/me")
    suspend fun getCurrentUserProfile(): Response<CurrentProfileResponse>
}