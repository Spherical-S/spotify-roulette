# Spotify Roulette 🎵🎲

> A multiplayer music guessing game for Android that connects nearby friends to guess whose Spotify library a mystery song belongs to.

---

## About The Project

**Spotify Roulette** transforms your group's music taste into a competitive local multiplayer game. Built for 2 to 5 players, the app syncs each player's Spotify library (Saved Tracks, Top Tracks, and Playlists) without requiring external servers. 

One player hosts the lobby while nearby friends seamlessly discover and join the room over local wireless connectivity. Once the game begins, the host's device streams a random mystery track from the combined music pool. Players inspect and listen to the active song and vote on which friend(s) have that track in their Spotify library.

### Gameplay Flow
1. **Lobby Setup:** The host creates a lobby while nearby players discover and join using peer-to-peer (serverless) connection.
2. **Library Aggregation:** The app pulls and aggregates tracks from each player's Spotify account.
3. **Listen & Guess:** A track plays on the host's device. Players select all group members they believe own the track.
4. **Scoring & Leaderboards:** Points are awarded for correct guesses (+3) and deducted for incorrect guesses (-1), along with speed bonuses for players who vote faster. The first player to reach 50 points wins!

---

## Screenshots & Demo

| Login | Lobby | Voting | Round Results | Final Standings |
| :---: | :---: | :---: | :---: | :---: |
| ![Login Screen](docs/media/login.png) | ![Lobby Screen](docs/media/lobby.png) | ![Voting Screen](docs/media/voting.png) | ![Round Results](docs/media/roundresults.png) | ![Game Over](docs/media/gameover.png) |

<details>
  <summary>📹 <b>Watch Gameplay Demo Video</b></summary>
  <br>
  <video src="docs/media/SpotifyRouletteDemo.mp4" controls width="100%"></video>
</details>

---

## Key Features

- **Serverless Local Multiplayer:** No backend servers needed. The app uses direct local peer-to-peer connectivity via Google Nearby Connections API.
- **Spotify OAuth 2.0 Integration:** Secure authentication supporting authorization code flow and automatic token refreshing + rate limit handling.
- **Real-Time Audio Control:** Direct integration with Spotify App Remote SDK to trigger playback and seek to track midpoints.
- **Smart Song Collection:** Asynchronous, paginated track gathering across user saved tracks, top tracks, and personal playlists.
- **Multi-Owner Matching:** Multi-selection voting that supports songs owned by single players, multiple players, or the entire group.
- **Game State Synchronization:** Custom payload messaging architecture handling player join/leave events, vote acknowledgments, round state, and score tracking.

---

## Technical Highlights

### Architecture & System Design
- **Language & Framework:** Built 100% in **Kotlin** targeting Android API Level 37 (Min SDK 24).
- **Core State Managers:**
  - `GameManager`: Centralized singleton controlling overall game lifecycle, track-to-owner mappings, voting & scoring calculations, round timers, and UI state broadcasting via `GameManagerListener`.
  - `LobbyManager`: Encapsulates low-level P2P networking via Google Nearby Connections API (`P2P_STAR`), managing device advertising, discovery, connection lifecycles, and binary JSON message transmission between host and clients.
  - `SpotifyAuthManager`: Handles Spotify OAuth 2.0 PKCE authentication, preference session storage, token expiration checks, and implements OkHttp `Authenticator` for silent background token refreshing on HTTP 401 errors.
  - `SpotifyRemoteManager`: Manages local playback via the Spotify App Remote SDK, handling asynchronous app connections, queued playback, and subscriber callbacks to seek tracks to their 50% midpoint.
  - `SongCollectionService`: Asynchronously fetches and aggregates music from Spotify REST endpoints (Saved Tracks, Top Tracks, User Playlists) using randomized batch sampling.
- **Asynchronous Execution & Thread Safety:** Heavy use of **Kotlin Coroutines**, `lifecycleScope`, and thread-safe concurrent collections (`ConcurrentHashMap`, `CopyOnWriteArrayList`) to manage network data pipelines and state synchronization without blocking the UI thread.

### Peer-to-Peer Networking (Google Nearby Connections)
- Operates on a **Star Network Topology** (`Strategy.P2P_STAR`) using Google Play Services Nearby Connections API over Wi-Fi Direct and Bluetooth.
- Devices automatically advertise and discover nearby hosts without manual IP configuration.
- Custom JSON payload protocol built over `LobbyMessage` data structures for binary payload distribution across connected endpoints.

### Spotify Web API & Remote Integration
- **REST Client:** **Retrofit 2** + **OkHttp 3** for interacting with Spotify's REST endpoints (`/v1/me`, `/v1/me/tracks`, `/v1/me/top/tracks`, `/v1/me/playlists`).
- **Token Refresh Authenticator:** Implemented OkHttp `Authenticator` interceptor for seamless, silent OAuth 2.0 token renewals upon receiving `401 Unauthorized` responses.
- **Spotify App Remote SDK:** Controls local Spotify media playback on the host device, using subscriber callbacks to dynamically seek to the 50% timestamp of playing tracks.


## Collaborators

This project was engineered as a collaborative effort.

- **[Anush Matevosyan]** - [GitHub](https://github.com/anush-matevosyan) • [LinkedIn](https://www.linkedin.com/in/anush-matevosyan/)
- **[Sadiq Shahid]** - [GitHub](https://github.com/your-username) • [LinkedIn](https://www.linkedin.com/in/sadiqshahid/)
- **[Viktorya Hovhannisyan]** - [GitHub](https://github.com/viktoryahovhannisyan) • [LinkedIn](https://www.linkedin.com/in/viktoryahovhannisyan/)

---

## Getting Started

### Prerequisites
1. **Android Studio**
2. **2+ Physical Android Devices** running Android 7.0 (API 24) or higher with Bluetooth and Wi-Fi enabled.
3. **Spotify Premium Account** (Required on host device for Spotify App Remote playback).
4. **Spotify Developer Account** to register your application.

### Spotify API Setup
1. Go to the [Spotify Developer Dashboard](https://developer.spotify.com/dashboard).
2. Create a new App and retrieve your **Client ID** and **Client Secret**.
3. In your Spotify App settings, add the following **Redirect URI**:
   ```
   com.mobiledev.spotifyroulette://callback
   ```

### Installation & Configuration
1. **Clone the Repository:**
   ```bash
   git clone https://github.com/your-username/spotify-roulette.git
   cd spotify-roulette
   ```

2. **Configure Environment Variables:**
   Create a `.env` file in the root directory:
   ```env
   SPOTIFY_CLIENT_ID=your_spotify_client_id_here
   SPOTIFY_CLIENT_SECRET=your_spotify_client_secret_here
   SPOTIFY_REDIRECT_URI=com.mobiledev.spotifyroulette://callback
   ```

3. **Build & Run:**
   Open the project in Android Studio, sync Gradle, connect your test devices, and hit **Run (Shift + F10)**.

---

## License
This project is for educational and portfolio demonstration purposes. All music rights belong to Spotify and respective copyright holders.
