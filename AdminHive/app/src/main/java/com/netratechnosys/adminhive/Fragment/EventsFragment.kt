package com.netratechnosys.adminhive.Fragment

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.netratechnosys.adminhive.Activity.CreateEventActivity
import com.netratechnosys.adminhive.Adapter.RecentEventAdapter
import com.netratechnosys.adminhive.Const
import com.netratechnosys.adminhive.Model.Event
import com.netratechnosys.adminhive.R
import com.netratechnosys.eventhive.Database.SupabaseHolder
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.realtime.realtime
import io.github.jan.supabase.realtime.selectAsFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class EventsFragment : Fragment() {

    private lateinit var recycleRecentEvent: RecyclerView
    private lateinit var recentEventAdapter: RecentEventAdapter
    private val eventList = mutableListOf<Event>()

    // Job to manage the refresh coroutine
    private var refreshJob: Job? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        val view = inflater.inflate(R.layout.fragment_events, container, false)

        recycleRecentEvent = view.findViewById(R.id.recycleRecentEvent)

        recentEventAdapter = RecentEventAdapter(
            eventList = eventList,
            onEditClick = { event ->
                val intent = Intent(context, CreateEventActivity::class.java)
                intent.putExtra("source_fragment", "events")

                // convert the whole Event object to JSON
                val eventJson = Json.encodeToString(event)
                intent.putExtra("event_data_json", eventJson)

                startActivity(intent)
            },
            onDeleteClick = { event ->
                // Show delete confirmation dialog
                Const(requireContext()).ShowDialog2(
                    alertMessage = "Are you sure you want to delete this event?"
                ) {
                    // This block executes when "Delete" is clicked
                    deleteEvent(event)
                }
            }
        )

        recycleRecentEvent.layoutManager = LinearLayoutManager(requireContext())
        recycleRecentEvent.adapter = recentEventAdapter

        setupSwipeActions() // ← add this

        fetchEvents()       // initial load

        observeEventsRealtime() // 🔥 realtime updates

        return view
    }

    @OptIn(SupabaseExperimental::class)
    private fun observeEventsRealtime() {
        lifecycleScope.launchWhenStarted {
            SupabaseHolder.client
                .from("add_event")
                .selectAsFlow(Event::id) // use primary key property here
                .collectLatest { updatedList ->
                    eventList.clear()
                    eventList.addAll(updatedList)
                    recentEventAdapter.updateList(eventList)
                }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // Stop refreshing when fragment is destroyed
        refreshJob?.cancel()
    }

    // 🔹 Fetch events from Supabase
    private fun fetchEvents() {
        lifecycleScope.launch {
            try {
                val response = SupabaseHolder.client
                    .from("add_event")
                    .select()
                    .decodeList<Event>()

                eventList.clear()
                eventList.addAll(response)
                recentEventAdapter.updateList(eventList)

                showSwipeHint() // ← show swipe hint after data loads

            } catch (e: Exception) {
                Log.e("EventsFragment", "Fetch error", e)
                Toast.makeText(requireContext(), "Failed to load events", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showSwipeHint() {
        recycleRecentEvent.post {
            if (eventList.isNotEmpty()) {

                // Wait until the first item is laid out
                recycleRecentEvent.viewTreeObserver.addOnGlobalLayoutListener(object :
                    android.view.ViewTreeObserver.OnGlobalLayoutListener {
                    override fun onGlobalLayout() {
                        recycleRecentEvent.viewTreeObserver.removeOnGlobalLayoutListener(this)

                        val firstViewHolder =
                            recycleRecentEvent.findViewHolderForAdapterPosition(0) ?: return
                        val itemView = firstViewHolder.itemView

                        val hintDistance = 60f       // swipe distance in pixels
                        val hintDuration = 500L      // duration per swipe
                        val totalTime = 6000L        // total hint time
                        val repeatCount = (totalTime / (hintDuration * 4)).toInt() // 4 = right+center+left+center

                        fun animateHint(repeatLeft: Int) {
                            if (repeatLeft <= 0) return

                            // Swipe right
                            itemView.animate()
                                .translationX(hintDistance)
                                .setDuration(hintDuration)
                                .withEndAction {
                                    // Back to center
                                    itemView.animate()
                                        .translationX(0f)
                                        .setDuration(hintDuration)
                                        .withEndAction {
                                            // Swipe left
                                            itemView.animate()
                                                .translationX(-hintDistance)
                                                .setDuration(hintDuration)
                                                .withEndAction {
                                                    // Back to center and repeat
                                                    itemView.animate()
                                                        .translationX(0f)
                                                        .setDuration(hintDuration)
                                                        .withEndAction { animateHint(repeatLeft - 1) }
                                                        .start()
                                                }
                                                .start()
                                        }
                                        .start()
                                }
                                .start()
                        }

                        animateHint(repeatCount)
                    }
                })
            }
        }
    }

    private fun setupSwipeActions() {
        val itemTouchHelperCallback = object : androidx.recyclerview.widget.ItemTouchHelper.SimpleCallback(
            0,
            androidx.recyclerview.widget.ItemTouchHelper.LEFT or androidx.recyclerview.widget.ItemTouchHelper.RIGHT
        ) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.adapterPosition
                val event = eventList[position]

                when (direction) {
                    androidx.recyclerview.widget.ItemTouchHelper.LEFT -> {
                        // Swipe left → Delete
                        Const(requireContext()).ShowDialog2(
                            alertMessage = "Are you sure you want to delete this event?"
                        ) {
                            deleteEvent(event)
                        }
                        recentEventAdapter.notifyItemChanged(position)
                    }

                    androidx.recyclerview.widget.ItemTouchHelper.RIGHT -> {
                        // Swipe right → Edit
                        val intent = Intent(context, CreateEventActivity::class.java)
                        intent.putExtra("source_fragment", "events")
                        intent.putExtra("event_data_json", Json.encodeToString(event))
                        startActivity(intent)
                        recentEventAdapter.notifyItemChanged(position)
                    }
                }
            }

            override fun getSwipeThreshold(viewHolder: RecyclerView.ViewHolder): Float {
                return 0.2f // must swipe 20% to trigger action
            }

            fun Int.dpToPx(context: Context): Int {
                return (this * context.resources.displayMetrics.density).toInt()
            }


            override fun onChildDraw(
                c: Canvas,
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                dX: Float,
                dY: Float,
                actionState: Int,
                isCurrentlyActive: Boolean
            ) {
                val itemView = viewHolder.itemView
                val context = recyclerView.context

                val maxSwipe = itemView.width * 0.2f
                val clampedDX = dX.coerceIn(-maxSwipe, maxSwipe)

                val background = ColorDrawable()
                val icon: Drawable?

                // 🔹 Responsive sizing
                val iconSize = (itemView.height * 0.4f).toInt()   // 40% of row height
                val iconMargin = (itemView.height - iconSize) / 2
                val horizontalMargin = 16.dpToPx(context)

                val iconTop = itemView.top + iconMargin
                val iconBottom = iconTop + iconSize

                when {
                    clampedDX > 0 -> { // Swipe Right → Edit
                        background.color = Color.parseColor("#1976D2")
                        background.setBounds(
                            itemView.left,
                            itemView.top,
                            itemView.left + clampedDX.toInt(),
                            itemView.bottom
                        )

                        icon = ContextCompat.getDrawable(context, R.drawable.ic_edit)
                        icon?.setBounds(
                            itemView.left + horizontalMargin,
                            iconTop,
                            itemView.left + horizontalMargin + iconSize,
                            iconBottom
                        )
                    }

                    clampedDX < 0 -> { // Swipe Left → Delete
                        background.color = Color.parseColor("#D32F2F")
                        background.setBounds(
                            itemView.right + clampedDX.toInt(),
                            itemView.top,
                            itemView.right,
                            itemView.bottom
                        )

                        icon = ContextCompat.getDrawable(context, R.drawable.ic_delete)
                        icon?.setBounds(
                            itemView.right - horizontalMargin - iconSize,
                            iconTop,
                            itemView.right - horizontalMargin,
                            iconBottom
                        )
                    }

                    else -> {
                        icon = null
                        background.setBounds(0, 0, 0, 0)
                    }
                }

                background.draw(c)
                icon?.draw(c)

                super.onChildDraw(
                    c,
                    recyclerView,
                    viewHolder,
                    clampedDX,
                    dY,
                    actionState,
                    isCurrentlyActive
                )
            }

            override fun getSwipeEscapeVelocity(defaultValue: Float): Float {
                return defaultValue * 1.5f
            }

            override fun getSwipeVelocityThreshold(defaultValue: Float): Float {
                return defaultValue * 1.5f
            }
        }

        val itemTouchHelper = androidx.recyclerview.widget.ItemTouchHelper(itemTouchHelperCallback)
        itemTouchHelper.attachToRecyclerView(recycleRecentEvent)
    }

    // 🔹 Delete an event
    private fun deleteEvent(event: Event) {
        lifecycleScope.launch {
            try {
                SupabaseHolder.client
                    .from("add_event")
                    .delete {
                        filter {
                            eq("name", event.name) // ⚠️ ideally use id
                        }
                    }

                Toast.makeText(requireContext(), "Event deleted", Toast.LENGTH_SHORT).show()
                fetchEvents() // refresh after delete

            } catch (e: Exception) {
                Log.e("EventsFragment", "Delete error", e)
            }
        }
    }
}
