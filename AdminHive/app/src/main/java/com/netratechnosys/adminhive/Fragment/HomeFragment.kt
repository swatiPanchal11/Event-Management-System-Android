package com.netratechnosys.adminhive.Fragment

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.ValueFormatter
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.netratechnosys.adminhive.Activity.CreateEventActivity
import com.netratechnosys.adminhive.Activity.EventBottomsheetActivity
import com.netratechnosys.adminhive.Model.Booking
import com.netratechnosys.adminhive.Model.BookingRealtime
import com.netratechnosys.adminhive.Model.DashboardFilterListener
import com.netratechnosys.adminhive.Model.DashboardRepository
import com.netratechnosys.adminhive.Model.DateFilterType
import com.netratechnosys.adminhive.Model.Event
import com.netratechnosys.adminhive.Model.User
import com.netratechnosys.adminhive.R
import com.netratechnosys.adminhive.ui.bottomsheet.DateRangeBottomsheetActivity
import com.netratechnosys.eventhive.Database.SupabaseHolder
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.realtime.selectAsFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class HomeFragment : Fragment(), DashboardFilterListener {

    private lateinit var btnManageEvent: FloatingActionButton
    private lateinit var totalBookings: TextView
    private lateinit var activeUsers: TextView
    private lateinit var dateFilter: TextView
    private lateinit var eventFilter: TextView
    private lateinit var revenueGenerated: TextView
    private lateinit var barChart: BarChart
    private lateinit var lineChart: LineChart
    private lateinit var pieChart: PieChart
    private lateinit var rvDate: RelativeLayout
    private lateinit var rvEvent: RelativeLayout
    private var dbTotalBookings = 0
    private var dbActiveUsers = 0
    private var dbRevenue = 0f
    private var selectedDateFilter: DateFilterType? = null
    private var selectedEventFilter: String? = null
    private var flowsStarted = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        Log.d("HomeFragment", "onCreateView called")

        val view = inflater.inflate(R.layout.fragment_home, container, false)

        btnManageEvent = view.findViewById(R.id.btnManageEvent)
        totalBookings = view.findViewById(R.id.totalBookings)
        activeUsers = view.findViewById(R.id.activeUsers)
        revenueGenerated = view.findViewById(R.id.revenueGenerated)
        barChart = view.findViewById(R.id.barChart)
        lineChart = view.findViewById(R.id.lineChart)
        pieChart = view.findViewById(R.id.pieChart)
        rvDate = view.findViewById(R.id.rvDate)
        rvEvent = view.findViewById(R.id.rvEvent)

        dateFilter = view.findViewById(R.id.dateFilter)
        eventFilter = view.findViewById(R.id.eventFilter)

        setupClickListeners() // Move your click listener setup into a separate function

        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Subscribe to realtime flows (once)
        if (!flowsStarted) {
            observeBookingsAndUsers()
            flowsStarted = true
        }

        // Initial fetch for dashboard
        fetchDashboardData()
    }


    private fun setupClickListeners() {
        btnManageEvent.setOnClickListener {
            Log.d("HomeFragment", "Manage Event button clicked")
            startActivity(Intent(context, CreateEventActivity::class.java))
        }

        rvDate.setOnClickListener {
            Log.d("HomeFragment", "Date filter clicked")
            val dateBottomSheet = DateRangeBottomsheetActivity()
            dateBottomSheet.setListener(object : DashboardFilterListener {
                override fun onDateFilterSelected(type: DateFilterType) {
                    selectedDateFilter = type
                    dateFilter.text = type.displayText
                    applyFilters()
                }

                override fun onEventFilterSelected(eventType: String?) {}

                override fun onClearFilters() {
                    selectedDateFilter = null
                    dateFilter.text = "Select Date"
                    applyFilters()
                }
            })
            dateBottomSheet.show(parentFragmentManager, "date_filter")
        }

        rvEvent.setOnClickListener {
            Log.d("HomeFragment", "Event filter clicked")
            val eventBottomSheet = EventBottomsheetActivity()
            eventBottomSheet.setListener(object : DashboardFilterListener {
                override fun onDateFilterSelected(type: DateFilterType) {}
                override fun onEventFilterSelected(eventType: String?) {
                    Log.d("HomeFragment", "Event filter selected: $eventType")
                    selectedEventFilter = eventType
                    applyFilters()
                }
                override fun onClearFilters() {
                    Log.d("HomeFragment", "Event filter cleared")
                    selectedEventFilter = null
                    applyFilters()
                }
            })
            eventBottomSheet.show(parentFragmentManager, "event_filter")
        }    }


    private fun fetchDashboardData() {
        Log.d("HomeFragment", "Fetching dashboard data")
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                dbTotalBookings = DashboardRepository.getTotalBookingsCount()
                dbActiveUsers = DashboardRepository.getTotalUsersCount()
                dbRevenue = DashboardRepository.getTotalRevenue()

                val formattedRevenue =
                    NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(dbRevenue)
                Log.d("HomeFragment", "DB values -> Bookings: $dbTotalBookings, Users: $dbActiveUsers, Revenue: $dbRevenue")

                // Only update TextViews here
                totalBookings.text = dbTotalBookings.toString()
                activeUsers.text = dbActiveUsers.toString()
                revenueGenerated.text = formattedRevenue

                // Apply filters only to charts
                applyFilters()
            } catch (e: Exception) {
                Log.e("HomeFragment", "Error fetching dashboard data", e)
                totalBookings.text = "0"
                activeUsers.text = "0"
                revenueGenerated.text = "₹0.00"
            }
        }
    }

    private fun applyFilters() {
        Log.d("HomeFragment", "Applying filters -> Date: $selectedDateFilter, Event: $selectedEventFilter")
        dateFilter.text = selectedDateFilter?.displayText ?: "All Dates"
        eventFilter.text = selectedEventFilter ?: "All Events"

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val (startDate, endDate) = getDateRange(selectedDateFilter)

                val bookingsFiltered = if (selectedDateFilter == null && selectedEventFilter == null) {
                    dbTotalBookings.toFloat()
                } else {
                    DashboardRepository.getBookingsCountFiltered(startDate, endDate, selectedEventFilter).toFloat()
                }

                val usersFiltered = if (selectedDateFilter == null && selectedEventFilter == null) {
                    dbActiveUsers.toFloat()
                } else {
                    DashboardRepository.getUsersCountFiltered(startDate, endDate, selectedEventFilter).toFloat()
                }

                val revenueFiltered = if (selectedDateFilter == null && selectedEventFilter == null) {
                    dbRevenue
                } else {
                    DashboardRepository.getRevenueFiltered(startDate, endDate, selectedEventFilter)
                }

                Log.d("HomeFragment", "Filtered values -> Bookings: $bookingsFiltered, Users: $usersFiltered, Revenue: $revenueFiltered")

                // ✅ Do NOT update TextViews here

                // Update charts with filtered data
                setupBarChart(bookingsFiltered, usersFiltered, revenueFiltered)
                setupLineChart(bookingsFiltered, usersFiltered, revenueFiltered)
                setupPieChart(bookingsFiltered, revenueFiltered, usersFiltered)

            } catch (e: Exception) {
                Log.e("HomeFragment", "Error applying filters", e)
            }
        }
    }

    private fun getDateRange(filter: DateFilterType?): Pair<String?, String?> {
        if (filter == null) {
            Log.d("HomeFragment", "No date filter selected")
            return Pair(null, null)
        }
        val now = java.time.LocalDate.now()
        val start: java.time.LocalDate
        val end: java.time.LocalDate
        when (filter) {
            DateFilterType.TODAY -> { start = now; end = now }
            DateFilterType.THIS_WEEK -> { start = now.with(java.time.DayOfWeek.MONDAY); end = now.with(java.time.DayOfWeek.SUNDAY) }
            DateFilterType.THIS_MONTH -> { start = now.withDayOfMonth(1); end = now.withDayOfMonth(now.lengthOfMonth()) }
            DateFilterType.THIS_YEAR -> { start = now.withDayOfYear(1); end = now.withDayOfYear(now.lengthOfYear()) }
        }
        Log.d("HomeFragment", "Date range computed -> Start: $start, End: $end")
        return Pair(start.toString(), end.toString())
    }

    override fun onDateFilterSelected(type: DateFilterType) {
        Log.d("HomeFragment", "Listener -> onDateFilterSelected: $type")
        selectedDateFilter = type
        dateFilter.text = type.name
        applyFilters()
    }

    override fun onEventFilterSelected(eventType: String?) {
        Log.d("HomeFragment", "Listener -> onEventFilterSelected: $eventType")
        selectedEventFilter = eventType
        eventFilter.text = eventType ?: "All Events"
        applyFilters()
    }

    override fun onClearFilters() {
        Log.d("HomeFragment", "Listener -> onClearFilters")
        selectedDateFilter = null
        selectedEventFilter = null
        dateFilter.text = "Date Range"
        eventFilter.text = "Event"
        applyFilters()
    }

    private fun setupBarChart(b: Float, u: Float, r: Float) {
        val entries = arrayListOf(
            BarEntry(0f, b),
            BarEntry(1f, u),
            BarEntry(2f, r)
        )

        val dataSet = BarDataSet(entries, "Dashboard Metrics").apply {
            setColors(
                Color.parseColor("#D9D6F0"),
                Color.parseColor("#BFD8E3"),
                Color.parseColor("#F5D6C6")
            )
            valueTextColor = Color.BLACK
            valueTextSize = 14f
            setDrawValues(true)
            barShadowColor = Color.LTGRAY
        }

        val labels = listOf("Bookings", "Booked Users", "Revenue")
        barChart.data = BarData(dataSet).apply {
            barWidth = 0.5f
        }

        barChart.apply {
            data = BarData(dataSet).apply {
                barWidth = 0.5f
            }

            animateY(1000)
            description.isEnabled = false
            legend.isEnabled = true
            legend.textSize = 12f
            legend.form = Legend.LegendForm.CIRCLE
            axisLeft.apply {
                textSize = 12f
                setDrawGridLines(true)
                gridColor = Color.LTGRAY
                spaceTop = 15f
            }

            axisRight.isEnabled = false
            xAxis.apply {
                valueFormatter = IndexAxisValueFormatter(labels)
                granularity = 1f
                textSize = 14f
                textColor = Color.DKGRAY
                position = XAxis.XAxisPosition.BOTTOM
                setDrawGridLines(false)
                spaceMin = 0.5f
                spaceMax = 0.5f
            }

            setDrawValueAboveBar(true)
            setFitBars(true)
            setExtraOffsets(10f, 10f, 10f, 15f)
            setTouchEnabled(false)
            isDragEnabled = false
            setScaleEnabled(false)
            setPinchZoom(false)
            setDoubleTapToZoomEnabled(false)

            invalidate()
        }

    }

    private fun setupLineChart(b: Float, u: Float, r: Float) {
        val entries = arrayListOf(
            Entry(0f, b),
            Entry(1f, u),
            Entry(2f, r)
        )

        val dataSet = LineDataSet(entries, "Dashboard Metrics").apply {
            color = Color.parseColor("#6C5B7B")
            lineWidth = 3f
            setDrawCircles(true)
            circleRadius = 6f
            circleHoleRadius = 3f
            setCircleColor(Color.parseColor("#355C7D"))
            valueTextColor = Color.BLACK
            valueTextSize = 12f
            setDrawFilled(true)
            fillColor = Color.parseColor("#D9D6F0")
            mode = LineDataSet.Mode.CUBIC_BEZIER
        }

        val labels = listOf("Bookings", "Booked Users", "Revenue")
        lineChart.apply {
            data = LineData(dataSet)
            description.isEnabled = false
            legend.isEnabled = true
            legend.textSize = 12f
            animateX(1000)

            axisRight.isEnabled = false
            axisLeft.apply {
                textSize = 12f
                setDrawGridLines(true)
                gridColor = Color.LTGRAY
                spaceTop = 15f
            }

            xAxis.apply {
                valueFormatter = IndexAxisValueFormatter(labels)
                granularity = 1f
                textSize = 14f
                textColor = Color.DKGRAY
                position = XAxis.XAxisPosition.BOTTOM
                setDrawGridLines(false)
                spaceMin = 0.5f
                spaceMax = 0.5f
            }

            setExtraOffsets(10f, 10f, 10f, 15f)
            setTouchEnabled(false)
            isDragEnabled = false
            setScaleEnabled(false)
            setPinchZoom(false)
            setDoubleTapToZoomEnabled(false)
            isHighlightPerTapEnabled = false
            invalidate()
        }
    }

    private fun setupPieChart(normal: Float, stemi: Float,  critical: Float) {

        val entries = ArrayList<PieEntry>()
        entries.add(PieEntry(normal, "Bookings"))
        entries.add(PieEntry(stemi, "Revenue"))
        entries.add(PieEntry(critical, "Booked Users"))
        val dataSet = PieDataSet(entries, "")
        val colors = ArrayList<Int>()
        colors.add(Color.parseColor("#D9D6F0"))
        colors.add(Color.parseColor("#F5D6C6"))
        colors.add(Color.parseColor("#BFD8E3"))

        dataSet.colors = colors

        dataSet.yValuePosition = PieDataSet.ValuePosition.OUTSIDE_SLICE
        dataSet.xValuePosition = PieDataSet.ValuePosition.OUTSIDE_SLICE
        dataSet.valueLinePart1Length = 0.5f // line part1 length
        dataSet.valueLinePart2Length = 0.3f // line part2 length
        dataSet.valueLineWidth = 1f
        dataSet.valueLineColor = Color.TRANSPARENT

        dataSet.sliceSpace = 1f
        dataSet.valueTextSize = 11f
        dataSet.setValueTextColors(colors) // label text color = slice color

        val data = PieData(dataSet)
        data.setValueFormatter(object : ValueFormatter() {
            override fun getFormattedValue(value: Float): String {
                return "" // not used
            }

            override fun getPieLabel(value: Float, entry: PieEntry): String {
                val rawValue = entry.value.toInt()

                val total = normal + stemi + critical
                val percentage = if (total > 0) Math.round((rawValue / total) * 100) else 0

                return entry.label + ": " + rawValue + " (" + percentage + "%)"
            }
        })

        pieChart.setTouchEnabled(false)
        pieChart.setData(data)
        pieChart.setUsePercentValues(true)
        pieChart.getDescription().setEnabled(false)
        pieChart.setDrawHoleEnabled(false)
        pieChart.setEntryLabelColor(Color.TRANSPARENT)
        pieChart.getLegend().setEnabled(true)
        pieChart.invalidate()
    }

    @OptIn(SupabaseExperimental::class)
    private fun observeBookingsAndUsers() {
        val client = SupabaseHolder.client

        // Listen to bookings table changes
        client.from("bookings")
            .selectAsFlow(/* primary key */ BookingRealtime::id)  // Use PK to cache items
            .onEach {
                // Whenever list of bookings changes, call your dashboard refresh
                fetchDashboardData()
            }
            .launchIn(viewLifecycleOwner.lifecycleScope)

        // Listen to users table changes
        client.from("users")
            .selectAsFlow(/* primary key */ /* use your primary key for user */ User::id)
            .onEach {
                fetchDashboardData()
            }
            .launchIn(viewLifecycleOwner.lifecycleScope)
    }

}
