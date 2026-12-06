package com.mobiledev.spotifyroulette.adapter

import android.annotation.SuppressLint
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
import android.transition.TransitionManager
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.mobiledev.spotifyroulette.R
import com.mobiledev.spotifyroulette.network.model.Player
import com.mobiledev.spotifyroulette.network.model.PlayerScore

class RoundVotesAdapter(
    private var scores: List<PlayerScore> = emptyList(),
    private var correctOwners: List<Player> = emptyList()
) : RecyclerView.Adapter<RoundVotesAdapter.ViewHolder>() {

    private val expandedPlayerIds = mutableSetOf<String>()

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val textPlayerName: TextView = view.findViewById(R.id.textPlayerName)
        val textVotedFor: TextView = view.findViewById(R.id.textVotedFor)
        val textScoreDelta: TextView = view.findViewById(R.id.textScoreDelta)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_round_result, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val context = holder.itemView.context
        val item = scores[position]

        // Player name with matching accent color
        val playerColor = PlayerColors.getColorForPlayer(item.player, position)
        holder.textPlayerName.text = item.player.displayName
        holder.textPlayerName.setTextColor(playerColor)

        // Left side: "Voted for Anna, Anush"
        val votedForNames = item.votedFor.map { it.displayName }
        if (votedForNames.isNotEmpty()) {
            holder.textVotedFor.text = context.getString(R.string.voted_for_players, votedForNames.joinToString(", "))
        } else {
            holder.textVotedFor.text = context.getString(R.string.voted_for_nobody)
        }

        // Toggle maxLines and ellipsize based on expansion state
        val isExpanded = expandedPlayerIds.contains(item.player.endpointID)
        if (isExpanded) {
            holder.textVotedFor.maxLines = Int.MAX_VALUE
            holder.textVotedFor.ellipsize = null
        } else {
            holder.textVotedFor.maxLines = 1
            holder.textVotedFor.ellipsize = TextUtils.TruncateAt.END
        }

        holder.itemView.setOnClickListener {
            val adapterPos = holder.bindingAdapterPosition
            if (adapterPos != RecyclerView.NO_POSITION) {
                val currentlyExpanded = expandedPlayerIds.contains(item.player.endpointID)
                (holder.itemView.parent as? ViewGroup)?.let { parent ->
                    TransitionManager.beginDelayedTransition(parent)
                }
                if (currentlyExpanded) {
                    expandedPlayerIds.remove(item.player.endpointID)
                    holder.textVotedFor.maxLines = 1
                    holder.textVotedFor.ellipsize = TextUtils.TruncateAt.END
                } else {
                    expandedPlayerIds.add(item.player.endpointID)
                    holder.textVotedFor.maxLines = Int.MAX_VALUE
                    holder.textVotedFor.ellipsize = null
                }
            }
        }

        // Calculate points breakdown (including speed bonus)
        val correctOwnerIds = correctOwners.map { it.endpointID }.toSet()
        var correctCount = 0
        var incorrectCount = 0

        for (votedPlayer in item.votedFor) {
            if (correctOwnerIds.contains(votedPlayer.endpointID)) {
                correctCount++
            } else {
                incorrectCount++
            }
        }

        val correctGuessPoints = correctCount * 3
        val incorrectPenalty = incorrectCount * -1 // negative or 0

        // Speed bonus is any positive score delta beyond correct guess points and penalty
        val speedBonus = maxOf(0, item.scoreDelta - (correctGuessPoints + incorrectPenalty))
        val positivePoints = correctGuessPoints + speedBonus

        val greenColor = ContextCompat.getColor(context, R.color.spotify_green)
        val redColor = ContextCompat.getColor(context, R.color.spotify_red)
        val secondaryColor = ContextCompat.getColor(context, R.color.spotify_text_secondary)

        val builder = SpannableStringBuilder()

        if (positivePoints > 0) {
            val start = builder.length
            builder.append("+$positivePoints pts")
            builder.setSpan(ForegroundColorSpan(greenColor), start, builder.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        if (incorrectPenalty < 0) {
            if (builder.isNotEmpty()) builder.append("  ")
            val start = builder.length
            builder.append("${incorrectPenalty} pt")
            builder.setSpan(ForegroundColorSpan(redColor), start, builder.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        if (builder.isEmpty()) {
            builder.append("0 pts")
            builder.setSpan(ForegroundColorSpan(secondaryColor), 0, builder.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        holder.textScoreDelta.text = builder
    }

    override fun getItemCount(): Int = scores.size

    @SuppressLint("NotifyDataSetChanged")
    fun updateScores(newScores: List<PlayerScore>, newCorrectOwners: List<Player> = emptyList()) {
        scores = newScores
        correctOwners = newCorrectOwners
        expandedPlayerIds.clear()
        notifyDataSetChanged()
    }
}