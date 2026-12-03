# Game Flow Plan & Tickets

This document outlines how the in-game flow works (the `GameInProgress` activity and its three states) and the tickets needed to build it.

---

## Part 1: Game Flow Overview

### GameInProgress Activity

- Starts when the host starts the lobby.
- The host broadcasts to all clients that the game has started, so every client launches the `GameInProgress` activity as well.
- All clients sync their `GameManager` to **State 1**.
- The activity initializes in State 1.

### State 1: Play a Song and Gather Votes

1. The host device starts a 30-second timer for the round.
2. The host device queries the song pool for a random song.
3. The host device plays the selected song using the `SpotifyRemoteManager`.
4. The host broadcasts the current song to all clients so they can update their front end.
5. Each client's UI shows the song, along with a vote button for each player in the lobby.
6. Players tap vote buttons to vote for one or multiple people.
7. When a player taps **Submit Vote**:
   - Their vote is transmitted to the host.
   - The host receives and logs the vote, then replies with a confirmation.
   - When the client receives the confirmation, its UI updates to show the vote was cast.
   - **The host must only accept the first vote request per player**, so votes aren't double counted due to flaky internet/Bluetooth connections.
8. When the host has received votes from all players (including itself) **or** the timer runs out, the host tallies the votes, moves to State 2, and broadcasts the state change to all clients.

### State 2: Show Votes of Last Round

- The host broadcasts the actual results to everyone, and all clients update their front end to display them.
- When ready, the host can tap a button to start the next round (back to State 1, broadcasting the state change).
- If the game is over (someone crossed the point threshold), go to State 3 and broadcast the state change to all clients.

### State 3: Show Final Results

- The host broadcasts everyone's points, and all clients update their front end accordingly.
- **Play Again** (host): broadcasts to everyone to clear all current game data, then goes to State 1.
- **Leave Lobby** (host): ends the lobby and sends everyone back home.
- **Leave** (each player): lets an individual player leave the game.

### State Summary

| State | Purpose | Moves on when |
|-------|---------|---------------|
| 1 | Play song, gather votes | All votes received or timer expires |
| 2 | Show round results | Host starts next round (→ 1) or point threshold reached (→ 3) |
| 3 | Show final results | Host clicks Play Again (→ 1) or leaves lobby |

---

## Part 2: Tickets

### Ticket #1: Add How to Play to Home Screen (Sat Nov 28th)
**Difficulty:** Easy

- [ ] Add a button in the home activity that opens a new activity explaining how to play the game.
- [ ] Add a back button that closes the instructions activity and returns to home.

---

### Ticket #2: Add Network Messages and Data Objects (Sat Nov 28th)
**Difficulty:** Medium

- [ ] Add missing values to the `MessageType` enum.
- [ ] Create a data payload model under the `network/model` package for each message type needed.

**Message types needed:**
- Start game
- Round start
- Submit vote
- Acknowledge vote
- Round results
- Game over
- Restart game

---

### Ticket #3: Start a Game, Enter State 1 (Tues Dec 1st)
**Difficulty:** Medium

- [ ] Add functionality to the start game button.
- [ ] The game should start on all devices.
- [ ] The host selects a random song and plays it via the `SpotifyRemoteManager`.
- [ ] All connected players' UIs display the currently playing song.

---

### Ticket #4: Accept Votes (Thurs Dec 3rd)
**Difficulty:** Medium/Hard

- [ ] Add functionality for hosts and clients to vote.
- [ ] The host should only accept one vote request per player.
- [ ] When a client's vote is acknowledged (or the host votes), update the UI to disable the submit vote button and the per-player vote buttons.
- [ ] When all players have voted or time runs out, the host tallies the votes.

---

### Ticket #5: Display Round and Final Results (Fri Dec 4th)
**Difficulty:** Easy/Medium

- [ ] When a player reaches the points threshold, end the game and display the final leaderboard.
- [ ] When the host clicks Play Again, reset the game state and restart the game, making sure all clients are synced.
- [ ] When the host clicks Leave Lobby, everyone is sent to the home activity.
- [ ] Ensure that when a player leaves, there are no errors and everyone else can still play.
- [ ] Only restart the game if there is more than just the host in the lobby (at least 2 players needed).

---

### Ticket #6: Clean Up UI and Edge Cases (Sun dec 6th)
**Difficulty:** Varies

- [ ] Make the UI prettier where needed.
- [ ] Experiment with adding profile picture images for voting and results screens.
- [ ] Ensure gameplay is smooth and works as expected.
- [ ] Fix any annoying bugs.
- [ ] Test and fix all edge cases with players or host leaving mid game
- [ ] Experiment with adding timer for voting period
- [ ] Remove redundant toast messages

---

## Ticket Summary

| # | Ticket | Difficulty |
|---|--------|------------|
| 1 | How to Play screen | Easy |
| 2 | Network messages & data objects | Medium |
| 3 | Start game, enter State 1 | Medium |
| 4 | Accept votes | Medium/Hard |
| 5 | Round and final results | Easy/Medium |
| 6 | UI cleanup & edge cases | Varies |
