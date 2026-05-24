package com.netratechnosys.eventhive.Fragment

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.netratechnosys.eventhive.Activity.EventDetailsActivity
import com.netratechnosys.eventhive.Activity.HighlightDetailsActivity
import com.netratechnosys.eventhive.Adapter.FilterAdapter
import com.netratechnosys.eventhive.Adapter.HighlightAdapter
import com.netratechnosys.eventhive.Adapter.UpcomingAdapter
import com.netratechnosys.eventhive.Const
import com.netratechnosys.eventhive.Database.SupabaseHolder
import com.netratechnosys.eventhive.Model.EventFilter
import com.netratechnosys.eventhive.Model.GetEvent
import com.netratechnosys.eventhive.Model.ItemFilter
import com.netratechnosys.eventhive.Model.UserEventAction
import com.netratechnosys.eventhive.R
import com.netratechnosys.eventhive.bottomsheet.FilterActivity
import com.prolificinteractive.materialcalendarview.CalendarDay
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.realtime.selectAsFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

class HomeFragment : Fragment() {

    private lateinit var recycleFilterCat: RecyclerView
    private lateinit var recycleHighlight: RecyclerView
    private lateinit var recycleUpcoming: RecyclerView
    private lateinit var ivFilter: ImageView
    private lateinit var editSearch: EditText
    private lateinit var currentUserId: String
    private var updateJob: Job? = null
    private var isFirstLoad = true
    private lateinit var highlightAdapter: HighlightAdapter
    private var selectedFilter: String = "All"
    private var currentFilter = EventFilter() // centralized filter state

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        val view = inflater.inflate(R.layout.fragment_home, container, false)

        recycleFilterCat = view.findViewById(R.id.recycleFilterCat)
        recycleHighlight = view.findViewById(R.id.recycleHighlight)
        recycleUpcoming = view.findViewById(R.id.recycleUpcoming)
        ivFilter = view.findViewById(R.id.ivFilter)
        editSearch = view.findViewById(R.id.editSearch)

        editSearch.addTextChangedListener { text ->
            val query = text.toString().trim()
            filterEventsByName(query)
        }

        val currentUser = Const(requireContext()).requireCurrentUser()
        currentUserId = currentUser.id.toString()

        setupFilterBottomSheet()
        setupCategoryRecycler()
        setupHighlightRecycler()
        setupUpcomingRecycler()
        observeUpcomingEventsRealtime()
        getHighlightEvents()

        return view
    }

    private fun filterEventsByName(query: String) {
        if (query.isEmpty()) {
            // Reset to normal lists
            observeUpcomingEventsRealtime()
            getHighlightEvents()
            return
        }

        // Helper function to capitalize first letter only
        fun capitalizeFirstLetter(text: String): String {
            return text.lowercase().replaceFirstChar { if (it.isLetter()) it.titlecase() else it.toString() }
        }

        // Filter upcoming events
        val upcomingAdapter = recycleUpcoming.adapter as? UpcomingAdapter
        upcomingAdapter?.let {
            val filteredUpcoming = it.items.filter { event ->
                event.name.contains(query, ignoreCase = true)
            }.map { event ->
                event.copy(name = capitalizeFirstLetter(event.name))
            }
            it.updateList(filteredUpcoming)
        }

        // Filter highlight events
        highlightAdapter?.let {
            val filteredHighlight = it.items.filter { event ->
                event.name.contains(query, ignoreCase = true)
            }.map { event ->
                event.copy(name = capitalizeFirstLetter(event.name))
            }
            it.updateList(filteredHighlight)
        }
    }



    private fun setupFilterBottomSheet() {
        ivFilter.setOnClickListener {
            val filterSheet = FilterActivity()
            filterSheet.filterListener = object : FilterActivity.OnFilterAppliedListener {
                override fun onFilterApplied(
                    selectedDateRange: Pair<CalendarDay?, CalendarDay?>?,
                    location: String?,
                    category: String?
                ) {
                    applyFilters(selectedDateRange, location, category, filterSheet)
                }
            }
            filterSheet.show(parentFragmentManager, "FilterBottomSheet")
        }
    }

    private fun setupCategoryRecycler() {
        recycleFilterCat.layoutManager =
            LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)

        // Create filter items
        val filterItem = arrayListOf(
            ItemFilter(null, "All", true), // default selected
            ItemFilter(R.drawable.music_filter, "Music"),
            ItemFilter(R.drawable.art_filter, "Art"),
            ItemFilter(R.drawable.travel_filter, "Travel"),
            ItemFilter(R.drawable.sport_filter, "Sports"),
            ItemFilter(R.drawable.tech_filter, "Tech")
        )

        // Set default category in currentFilter
        currentFilter.category = null
        selectedFilter = "All"

        // Initialize adapter
        val adapter = FilterAdapter(filterItem, recycleFilterCat) { filterName ->
            selectedFilter = filterName
            currentFilter.category = if (filterName == "All") null else filterName

            observeUpcomingEventsRealtime()
            getHighlightEvents()
        }

        recycleFilterCat.adapter = adapter
    }

    @OptIn(SupabaseExperimental::class)
    private fun observeUpcomingEventsRealtime() {
        Log.d("RealtimeUpcoming", "Starting observeUpcomingEventsRealtime()")

        val flow = SupabaseHolder.client
            .from("add_event")
            .selectAsFlow(GetEvent::id)

        // 1️⃣ Create adapter
        val adapter = UpcomingAdapter(
            items = mutableListOf(),
            currentUserId = currentUserId,
            coroutineScope = viewLifecycleOwner.lifecycleScope,
            onItemClick = { clickedEvent ->
                Log.d("RealtimeUpcoming", "Clicked event: ${clickedEvent.id}")
                startActivity(
                    Intent(context, EventDetailsActivity::class.java)
                        .putExtra("event", clickedEvent)
                )
            }
        )

        // 2️⃣ Set adapter to RecyclerView
        recycleUpcoming.adapter = adapter

        // 3️⃣ Start observing realtime save states
        adapter.observeSaveStateRealtime()

        recycleUpcoming.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            flow.collect { events ->
                Log.d("RealtimeUpcoming", "Realtime flow emitted ${events.size} events")

                try {
                    val now = OffsetDateTime.now()
                    Log.d("RealtimeUpcoming", "Current time: $now")

                    // 1️⃣ Filter upcoming events
                    val upcomingEvents = events.filter { OffsetDateTime.parse(it.start_date_time).isAfter(now) }
                    Log.d("RealtimeUpcoming", "Filtered upcoming events: ${upcomingEvents.size}")

                    // 2️⃣ Fetch current user's saved actions
                    val userActions = SupabaseHolder.client
                        .from("user_event_actions")
                        .select { filter { eq("user_id", currentUserId) } }
                        .decodeList<UserEventAction>() ?: emptyList()
                    Log.d("RealtimeUpcoming", "Fetched ${userActions.size} user actions for user $currentUserId")

                    // 3️⃣ Merge events with user-specific save states
                    val eventsWithSave = upcomingEvents.map { event ->
                        val action = userActions.find { it.eventId == event.id }
                        val saveState = action?.isSave ?: false
                        Log.d("RealtimeUpcoming", "Event ${event.id} save state: $saveState")
                        event.copy(is_save = saveState)
                    }
                    Log.d("RealtimeUpcoming", "Merged events with save states")

                    // 4️⃣ Apply local filter
                    val filteredEvents = applyFilterLocally(eventsWithSave, currentFilter)
                    Log.d("RealtimeUpcoming", "Filtered events after local filter: ${filteredEvents.size}")

                    // 5️⃣ Update adapter
                    adapter.updateList(filteredEvents)
                    Log.d("RealtimeUpcoming", "Adapter updated with ${filteredEvents.size} events")
                } catch (e: Exception) {
                    Log.e("RealtimeUpcoming", "Error processing realtime events", e)
                }
            }
        }
    }

    private fun setupHighlightRecycler() {
        recycleHighlight.layoutManager =
            LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
    }

    private fun setupUpcomingRecycler() {
        recycleUpcoming.layoutManager = GridLayoutManager(context, 2)
    }

    private fun applyFilters(
        dateRange: Pair<CalendarDay?, CalendarDay?>?,
        location: String?,
        category: String?,
        filterSheet: FilterActivity
    ) {
        currentFilter.dateRange = dateRange
        currentFilter.location = location
        currentFilter.category = if (dateRange != null || !location.isNullOrBlank()) null else currentFilter.category

        observeUpcomingEventsRealtime()
        getHighlightEvents()

        filterSheet.dismiss()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        updateJob?.cancel()
    }

    private fun getHighlightEvents() {
        lifecycleScope.launch {
            if (isFirstLoad) {
                Const(requireContext()).SetProgress(true)
                Log.d("HighlightEvents", "Showing progress")
            }

            try {
                val nowIso = OffsetDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
                val events = SupabaseHolder.client
                    .from("add_event")
                    .select {
                        filter { lt("start_date_time", nowIso) }
                        order("start_date_time", Order.DESCENDING)
                    }
                    .decodeList<GetEvent>() ?: emptyList()
                Log.d("HighlightEvents", "Fetched ${events.size} events from Supabase")

                val filteredEvents = applyFilterLocally(events, currentFilter)
                Log.d("HighlightEvents", "Filtered highlight events: ${filteredEvents.size}")

                // Fetch user actions for likes
                val userActions = SupabaseHolder.client
                    .from("user_event_actions")
                    .select { filter { eq("user_id", currentUserId) } }
                    .decodeList<UserEventAction>() ?: emptyList()

                val mergedEvents = filteredEvents.map { event ->
                    val action = userActions.find { it.eventId == event.id }
                    val isLiked = action?.isLike ?: false
                    Log.d("HighlightEvents", "Event ${event.id} like state: $isLiked")
                    event.copy(is_like = isLiked)
                }

                // Initialize adapter
                highlightAdapter = HighlightAdapter(
                    items = mergedEvents.toMutableList(),
                    currentUserId = currentUserId,
                    coroutineScope = viewLifecycleOwner.lifecycleScope,
                    onItemClick = { clickedEvent ->
                        startActivity(
                            Intent(context, HighlightDetailsActivity::class.java)
                                .putExtra("event", clickedEvent)
                        )
                    }
                )

// 🔥 start realtime observers
                highlightAdapter.observeLikeStateRealtime()
                highlightAdapter.observeAverageRatingRealtime()

                recycleHighlight.adapter = highlightAdapter

                // Start observing likes in realtime
                highlightAdapter.observeLikeStateRealtime()
                Log.d("HighlightEvents", "Started observing highlight likes in realtime")

            } catch (e: Exception) {
                Log.e("HighlightEvents", "Error fetching highlight events", e)
            } finally {
                if (isFirstLoad) {
                    Const(requireContext()).SetProgress(false)
                    isFirstLoad = false
                    Log.d("HighlightEvents", "Hiding progress")
                }
            }
        }
    }

    private fun applyFilterLocally(events: List<GetEvent>, filter: EventFilter): List<GetEvent> {
        val dateRange = filter.dateRange
        val location = filter.location?.takeIf { it.isNotBlank() }
        val category = filter.category

        return events.filter { event ->
            val eventDate = OffsetDateTime.parse(event.start_date_time).toLocalDate()

            val dateMatch = dateRange?.let { (startDay, endDay) ->
                val startDate = startDay?.let { java.time.LocalDate.of(it.year, it.month + 1, it.day) }
                val endDate = endDay?.let { java.time.LocalDate.of(it.year, it.month + 1, it.day) }
                (startDate == null || !eventDate.isBefore(startDate)) &&
                        (endDate == null || !eventDate.isAfter(endDate))
            }

            val locationMatch = location?.let { event.location.contains(it, true) }

            val categoryMatch = category?.let { event.event_type.equals(it, true) } ?: true

            when {
                dateMatch != null && locationMatch != null -> dateMatch || locationMatch // either
                dateMatch != null -> dateMatch
                locationMatch != null -> locationMatch
                else -> true // no date & location → match all
            } && categoryMatch
        }
    }

}
