package com.netratechnosys.eventhive.Adapter

import android.icu.text.SimpleDateFormat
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
import java.util.Date
import java.util.Locale

class UpcomingAdapter(
    val items: MutableList<GetEvent>,
    private val currentUserId: String,
    private val coroutineScope: CoroutineScope,
    private val onItemClick: ((GetEvent) -> Unit)? = null
) : RecyclerView.Adapter<UpcomingAdapter.MyViewHolder>() {

    inner class MyViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imgEvent: ImageView = itemView.findViewById(R.id.imgEvent)
        val imgSave: ImageView = itemView.findViewById(R.id.imgSave)
        val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        val tvLocation: TextView = itemView.findViewById(R.id.tvLocation)
        val tvDateTime: TextView = itemView.findViewById(R.id.tvDateTime)

        init {
            itemView.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) onItemClick?.invoke(items[pos])
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        MyViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.item_upcoming_event, parent, false))

    private fun formatEventDate(dateStr: String): String {
        return try {
            // Try parsing "yyyy-MM-dd'T'HH:mm:ss" or ISO 8601 style
            val isoDate = dateStr.substringBefore("Z") // remove Z if present
            val inputFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
            val date: Date = inputFormat.parse(isoDate) ?: return dateStr

            // Output format
            val outputFormat = SimpleDateFormat("EEE, dd MMM, h:mm a", Locale.getDefault())
            outputFormat.format(date)
        } catch (e: Exception) {
            try {
                // Fallback for "yyyy-MM-dd HH:mm:ss"
                val inputFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                val date: Date = inputFormat.parse(dateStr) ?: return dateStr
                val outputFormat = SimpleDateFormat("EEE, dd MMM, h:mm a", Locale.getDefault())
                outputFormat.format(date)
            } catch (e2: Exception) {
                // If parsing fails
                dateStr
            }
        }
    }

    override fun onBindViewHolder(holder: MyViewHolder, position: Int) {
        val item = items[position]

        // Load image
        Glide.with(holder.imgEvent.context)
            .load(item.images.firstOrNull())
            .placeholder(R.drawable.art1)
            .into(holder.imgEvent)

        holder.tvTitle.text = item.name
        holder.tvLocation.text = item.location
        holder.tvDateTime.text = formatEventDate(item.start_date_time)

        // Initial save icon
        holder.imgSave.setImageResource(if (item.is_save) R.drawable.ic_white_bookmark else R.drawable.saved)

        // Save click listener
        holder.imgSave.setOnClickListener {
            // 1️⃣ Toggle local state
            item.is_save = !item.is_save
            Log.d("AdapterSave", "Clicked save: Event ${item.id} → ${item.is_save}")

            // 2️⃣ Animate icon
            holder.imgSave.setImageResource(if (item.is_save) R.drawable.ic_white_bookmark else R.drawable.saved)
            holder.imgSave.animate()
                .scaleX(1.5f).scaleY(1.5f).setDuration(150)
                .withEndAction {
                    holder.imgSave.animate().scaleX(1f).scaleY(1f).setDuration(150).start()
                    Log.d("AdapterSave", "Completed save animation for event ${item.id}")
                }.start()

            // 3️⃣ Sync to DB
            coroutineScope.launch {
                try {
                    Log.d("AdapterSave", "Syncing save state to DB for event ${item.id} → ${item.is_save}")
                    SupabaseHolder.client
                        .from("user_event_actions")
                        .upsert(
                            listOf(
                                UserEventActionUpsert(
                                    user_id = currentUserId,
                                    event_id = item.id!!,
                                    is_save = item.is_save
                                )
                            )
                        ) { onConflict = "user_id,event_id" }
                    Log.d("AdapterSave", "Save state synced successfully for event ${item.id}")
                } catch (e: Exception) {
                    Log.e("AdapterSave", "Failed to sync save for event ${item.id}", e)
                }
            }
        }
    }

    override fun getItemCount() = items.size

    fun updateList(newItems: List<GetEvent>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    // 🔹 OBSERVE REALTIME SAVE STATE
    @OptIn(SupabaseExperimental::class)
    fun observeSaveStateRealtime() {
        coroutineScope.launch {
            try {
                SupabaseHolder.client
                    .from("user_event_actions")
                    .selectAsFlow(UserEventAction::eventId)
                    .collect { actions ->
                        val userActions = actions.filter { it.userId == currentUserId }
                        val updatedEvents = items.map { event ->
                            val action = userActions.find { it.eventId == event.id }
                            val isSaved = action?.isSave ?: false
                            if (event.is_save != isSaved) {
                                Log.d("AdapterSaveRealtime", "Event ${event.id} save state updated: ${event.is_save} → $isSaved")
                            }
                            event.copy(is_save = isSaved)
                        }
                        updateList(updatedEvents)
                    }
            } catch (e: Exception) {
                Log.e("AdapterSaveRealtime", "Error observing save state", e)
            }
        }
    }
}
