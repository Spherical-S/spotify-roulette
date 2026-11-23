package com.mobiledev.spotifyroulette.spotify

import com.mobiledev.spotifyroulette.spotify.model.CurrentProfileResponse
import com.mobiledev.spotifyroulette.spotify.model.PlaylistTracksResponse
import com.mobiledev.spotifyroulette.spotify.model.PlaylistsResponse
import com.mobiledev.spotifyroulette.spotify.model.SavedTracksResponse
import com.mobiledev.spotifyroulette.spotify.model.Token
import com.mobiledev.spotifyroulette.spotify.model.TopTracksResponse
import retrofit2.Response
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

// Define all endpoints and match them to their corresponding response data model
interface SpotifyApiService {
    @FormUrlEncoded
    @POST("api/token")
    suspend fun getAccessTokenFromCode(
        @Field("grant_type") grantType: String = "authorization_code",
        @Field("code") code: String,
        @Field("redirect_uri") redirectUri: String,
    ): Response<Token>

    @FormUrlEncoded
    @POST("api/token")
    suspend fun getRefreshedAccessToken(
        @Field("grant_type") grantType: String = "refresh_token",
        @Field("refresh_token") refreshToken: String,
    ): Response<Token>

    @GET("v1/me")
    suspend fun getCurrentUserProfile(): Response<CurrentProfileResponse>

    @GET("v1/me/tracks")
    suspend fun getSavedTracks(
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0,
    ): Response<SavedTracksResponse>

    @GET("v1/me/top/tracks")
    suspend fun getTopTracks(
        @Query("time_range") timeRange: String = "long_term",
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0,
    ): Response<TopTracksResponse>

    @GET("v1/playlists/{playlist_id}/items")
    suspend fun getPlaylistTracks(
        @Path("playlist_id") playlistId: String,
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0,
    ): Response<PlaylistTracksResponse>

    @GET("v1/me/playlists")
    suspend fun getUserPlaylists(
        @Query("limit") limit: Int = 50,
    ): Response<PlaylistsResponse>
}
