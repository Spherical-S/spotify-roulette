package com.mobiledev.spotifyroulette.adapter

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import coil.transform.CircleCropTransformation
import com.google.android.material.card.MaterialCardView
import com.mobiledev.spotifyroulette.R
import com.mobiledev.spotifyroulette.network.model.PlayerScore

class RoundResultsAdapter(
    private var scores: List<PlayerScore> = emptyList()
) : RecyclerView.Adapter<RoundResultsAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val textBarScore: TextView = view.findViewById(R.id.textBarScore)
        val viewBarPill: MaterialCardView = view.findViewById(R.id.viewBarPill)
        val imgBarPlayerProfile: ImageView = view.findViewById(R.id.imgBarPlayerProfile)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_round_bar, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val context = holder.itemView.context
        val item = scores[position]

        // Set score number on top and player profile picture at bottom
        holder.textBarScore.text = "${item.totalScore}"
        holder.imgBarPlayerProfile.load(item.player.profilePicUrl) {
            crossfade(true)
            placeholder(R.drawable.ic_default_profile)
            error(R.drawable.ic_default_profile)
            fallback(R.drawable.ic_default_profile)
            transformations(CircleCropTransformation())
        }

        // Set matching player color for the vertical bar
        val playerColor = PlayerColors.getColorForPlayer(item.player, position)
        holder.viewBarPill.setCardBackgroundColor(playerColor)

        // Dynamically calculate vertical bar height based on points
        val maxScoreInRound = scores.maxOfOrNull { it.totalScore }?.coerceAtLeast(1) ?: 1
        val maxBarHeightDp = 110 // Height for top scorer
        val minBarHeightDp = 24  // Small pill height for 0 points

        val currentScore = maxOf(0, item.totalScore)
        val calculatedHeightDp = minBarHeightDp + ((currentScore.toFloat() / maxScoreInRound.toFloat()) * (maxBarHeightDp - minBarHeightDp)).toInt()

        // Convert dp to px and apply to view height
        val density = context.resources.displayMetrics.density
        val heightPx = (calculatedHeightDp * density).toInt()

        val params = holder.viewBarPill.layoutParams
        params.height = heightPx
        holder.viewBarPill.layoutParams = params
    }

    override fun getItemCount(): Int = scores.size

    @SuppressLint("NotifyDataSetChanged")
    fun updateScores(newScores: List<PlayerScore>) {
        scores = newScores
        notifyDataSetChanged()
    }
}