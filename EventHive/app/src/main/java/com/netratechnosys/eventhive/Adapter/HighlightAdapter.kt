package com.netratechnosys.eventhive.Adapter

import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.netratechnosys.eventhive.Database.SupabaseHolder
import com.netratechnosys.eventhive.Model.GetEvent
import com.netratechnosys.eventhive.Model.UserEventAction
import com.netratechnosys.eventhive.Model.UserEventActionUpsert
import com.netratechnosys.eventhive.R
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.realtime.selectAsFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class HighlightAdapter(
    val items: MutableList<GetEvent>,
    private val currentUserId: String,
    private val coroutineScope: CoroutineScope,
    private val onItemClick: ((GetEvent) -> Unit)? = null
) : RecyclerView.Adapter<HighlightAdapter.MyViewHolder>() {

    private val avgRatingMap = mutableMapOf<Int, Float>()

    inner class MyViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val image: ImageView = itemView.findViewById(R.id.imgHighlight)
        val title: TextView = itemView.findViewById(R.id.txtTitle)
        val location: TextView = itemView.findViewById(R.id.txtLocation)
        val heartIcon: ImageView = itemView.findViewById(R.id.imgLike)    // is_like
        val rating: TextView = itemView.findViewById(R.id.txtRatings)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MyViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_highlight, parent, false)
        return MyViewHolder(view)
    }

    override fun onBindViewHolder(holder: MyViewHolder, position: Int) {
        val item = items[position]

        // Load event image
        if (item.images.isNotEmpty()) {
            Glide.with(holder.image.context)
                .load(item.images[0])
                .placeholder(R.drawable.art)
                .into(holder.image)
        }

        // Set texts
        holder.title.text = item.name
        holder.location.text = item.location
        val eventId = item.id
        val avg = if (eventId != null) avgRatingMap[eventId] ?: 1f else 1f
        holder.rating.text = String.format("%.1f", avg)

        // Set heart icon for is_like
        holder.heartIcon.setImageResource(
            if (item.is_like) R.drawable.favorite_filled else R.drawable.favorite
        )

        // Toggle is_like on click
        holder.heartIcon.setOnClickListener {
            toggleLike(item, holder.heartIcon)
        }

        // Item click
        holder.itemView.setOnClickListener { onItemClick?.invoke(item) }
    }

    override fun getItemCount(): Int = items.size

    private fun animateIcon(icon: ImageView) {
        icon.animate().scaleX(1.2f).scaleY(1.2f).setDuration(100).withEndAction {
            icon.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
        }.start()
    }
    // Toggle like locally + animate + sync with Supabase
    private fun toggleLike(event: GetEvent, iconView: ImageView) {
        // 1️⃣ Toggle local state
        event.is_like = !event.is_like
        iconView.setImageResource(if (event.is_like) R.drawable.favorite_filled else R.drawable.favorite)
        animateIcon(iconView)
        Log.d("HighlightLike", "Clicked like: Event ${event.id} → ${event.is_like}")

        // 2️⃣ Sync to Supabase user_event_actions table
        coroutineScope.launch {
            try {
                SupabaseHolder.client
                    .from("user_event_actions")
                    .upsert(
                        listOf(
                            UserEventActionUpsert(
                                user_id = currentUserId,
                                event_id = event.id!!,
                                is_like = event.is_like
                            )
                        )
                    ) { onConflict = "user_id,event_id" }
                Log.d("HighlightLike", "is_like synced to DB for event ${event.id}")
            } catch (e: Exception) {
                Log.e("HighlightLike", "Failed to sync is_like", e)
            }
        }
    }
    // 🔹 Realtime observation
    @OptIn(SupabaseExperimental::class)
    fun observeLikeStateRealtime() {
        // Use the lifecycleScope of the RecyclerView owner
        coroutineScope.launch {
            try {
                SupabaseHolder.client
                    .from("user_event_actions")
                    .selectAsFlow(UserEventAction::eventId)
                    .collect { actions ->
                        val userActions = actions.filter { it.userId == currentUserId }
                        val updatedEvents = items.map { event ->
                            val action = userActions.find { it.eventId == event.id }
                            val isLiked = action?.isLike ?: false
                            if (event.is_like != isLiked) {
                                Log.d("HighlightLikeRealtime", "Event ${event.id} like state updated: ${event.is_like} → $isLiked")
                            }
                            event.copy(is_like = isLiked)
                        }
                        updateList(updatedEvents)
                    }
            } catch (e: Exception) {
                if (e !is kotlinx.coroutines.CancellationException) {
                    Log.e("HighlightLikeRealtime", "Error observing like state", e)
                } else {
                    Log.d("HighlightLikeRealtime", "Realtime job cancelled (normal on destroy)")
                }
            }
        }
    }

    @OptIn(SupabaseExperimental::class)
    fun observeAverageRatingRealtime() {
        coroutineScope.launch {
            try {
                SupabaseHolder.client
                    .from("user_event_actions")
                    .selectAsFlow(UserEventAction::eventId)
                    .collect { actions ->

                        // avg rating per event (all users)
                        val newMap = actions
                            .groupBy { it.eventId }
                            .mapValues { (_, list) ->
                                val ratings = list.mapNotNull { it.rating }
                                if (ratings.isNotEmpty()) ratings.average().toFloat() else 1f
                            }

                        avgRatingMap.clear()
                        avgRatingMap.putAll(newMap)

                        // refresh UI
                        notifyDataSetChanged()
                    }

            } catch (e: Exception) {
                if (e !is kotlinx.coroutines.CancellationException) {
                    Log.e("HighlightRatingRealtime", "Error observing rating state", e)
                }
            }
        }
    }

    fun updateList(newItems: List<GetEvent>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }
}
