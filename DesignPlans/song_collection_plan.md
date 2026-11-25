New file under spotify package - SongCollectionService

* Initialized by currentUser
* On init, get all the players playlists (or a maximum of 50). keep their ids and length in an array (defined below)
* Keeps track of total number of saved songs in the users profile + number of songs received from saved songs endpoint so far, number of playlists and how many songs in each + number received from each playlist, and number of tracks in top items + number of tracks received from top tracks endpoint so far.

  * These are initialized on the first call of their respective categories and are a returned field from the spotify api For playlists, keep track of a 2d array \[\[playlistid, num songs in playlist, num songs received from this playlist so far]]
* Every time there is a request to get more songs, randomly choose between getting saved songs, songs saved in a playlist, tracks in their top items. Keep track of the number of songs received from each category, and when we've hit the total, remove that category from the pool so that on the next request we dont try that category again.

  * if playlist is the selected methodology, choose the playlist with the most songs remaining and at least 10 songs remaining, if no such playlist exists, remove the playlist category from the pool of methods and try again with a new method
  * If all methods are exhausted, return a symbol or error that tells currentUser to stop querying for songs Skip returning items that are not songs (playlists can contain podcast episodes) and songs that are not playable



New data object - Song

* Has spotifyId, name, artist, and image
* Two songs are the same if their spotify id matches (for hashing purposes)
* need to override equals() and hashCode()



CurrentUser updates

* Maintain a set of unique song objects that apply to this user (unique by spotify id)
* On populateUserData success, initialize songCollectionService to update the list of songs
* Use songCollectionService to get new songs every 10 seconds until the song set contains 1000 songs
* Pause song collection when the app is in the background



GameManager/LobbyMessage updates

* Make song pool mapping object with key being a song object and value being a list of player objects the song applies to

  * The song pool map ONLY exists in the host, all other players will have the map in GameManager but it will be empty. The host does not broadcast the map to clients
* Add functionality on joining a lobby, incrementally send batches of 100 songs to the host until all songs are sent

  * also send new songs added to the local set of songs to the host whenever new songs are added
* Add functionality on creating a lobby, update song pool mapping with hosts songs

  * Also make it so that when the host gets more songs after already creating the lobby, it updates the CurrentUser song set (already done) and the song mapping pool.
* Add functionality on receiving a player joining your lobbys songs, update song pool mapping with their songs
* Add functionality on a player leaving the lobby, update song pool to remove that players song associations



LobbyMessage updates

* Add message type to send songs to the host



SpotifyApiService updates

* Add /v1/me/tracks to get users saved (liked) tracks. always use limit of 50. Takes an input field for offset
* Add /v1/me/top/tracks?time\_range=long\_term to get users top tracks. always use limit of 50. takes an input field for offset
* Add /v1/playlists/{playlist\_id}/items to get items from a specified playlist. always use limit of 50. takes an input field for offset
* Add /v1/me/playlists to get this users playlists. Always use a limit of 50. no offset needed
* If we hit a 429 (rate limit), pause all requests and wait 30 seconds then retry (In SpotifyWebClient)

