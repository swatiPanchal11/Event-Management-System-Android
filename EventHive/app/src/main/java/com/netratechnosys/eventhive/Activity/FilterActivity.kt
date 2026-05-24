package com.netratechnosys.eventhive.bottomsheet

import SelectedDayDecorator
import android.graphics.Color
import android.os.Bundle
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.res.ResourcesCompat
import com.google.android.flexbox.FlexboxLayout
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.netratechnosys.eventhive.R
import com.prolificinteractive.materialcalendarview.CalendarDay
import com.prolificinteractive.materialcalendarview.CalendarMode
import com.prolificinteractive.materialcalendarview.MaterialCalendarView
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar
import java.util.Date

class FilterActivity : BottomSheetDialogFragment() {

    interface OnFilterAppliedListener {
        fun onFilterApplied(
            selectedDateRange: Pair<CalendarDay?, CalendarDay?>?,
            location: String?,
            category: String?
        )
    }

    var filterListener: OnFilterAppliedListener? = null

    private lateinit var imgClose: ImageView
    private lateinit var calendarView: MaterialCalendarView
    private lateinit var btnFilter: TextView
    private lateinit var btnClear: TextView
    // Persist filter selections across fragment recreation
    private var selectedDateRange: Pair<CalendarDay?, CalendarDay?>? = null
    private var selectedLocation: String? = null


    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.activity_filter, container, false)

        val filterList = listOf("New York", "Paris", "London", "India", "China")
        val filterContainer = view.findViewById<FlexboxLayout>(R.id.searchHistory)

        val tvToday = view.findViewById<LinearLayout>(R.id.tvToday)
        val tvTomorrow = view.findViewById<LinearLayout>(R.id.tvTomorrow)
        val tvThisWeek = view.findViewById<LinearLayout>(R.id.tvThisWeek)
        val tvThisMonth = view.findViewById<LinearLayout>(R.id.tvThisMonth)
        val tvCustomDateRange = view.findViewById<LinearLayout>(R.id.tvCustomDateRange)
        btnFilter = view.findViewById(R.id.btnFilter)
        btnClear = view.findViewById(R.id.btnClear)

        val dateOptions = listOf(tvToday, tvTomorrow, tvThisWeek, tvThisMonth, tvCustomDateRange)
        var selectedDateRange: Pair<CalendarDay?, CalendarDay?>? = null

        // Reset selection backgrounds
        fun resetBackgrounds() {
            dateOptions.forEach { it.setBackgroundResource(R.drawable.calender_shape) }
        }

        // Helper function to convert LocalDate to Calendar
        fun LocalDate.toCalendar(): Calendar {
            val cal = Calendar.getInstance()
            cal.time = Date.from(this.atStartOfDay(ZoneId.systemDefault()).toInstant())
            return cal
        }

// Handle shortcuts
        tvToday.setOnClickListener {
            resetBackgrounds()
            tvToday.setBackgroundResource(R.drawable.calender_shape_selected)
            val today = LocalDate.now()
            selectedDateRange = Pair(CalendarDay.from(today.toCalendar()), CalendarDay.from(today.toCalendar()))
        }

        tvTomorrow.setOnClickListener {
            resetBackgrounds()
            tvTomorrow.setBackgroundResource(R.drawable.calender_shape_selected)
            val tomorrow = LocalDate.now().plusDays(1)
            selectedDateRange = Pair(CalendarDay.from(tomorrow.toCalendar()), CalendarDay.from(tomorrow.toCalendar()))
        }

        tvThisWeek.setOnClickListener {
            resetBackgrounds()
            tvThisWeek.setBackgroundResource(R.drawable.calender_shape_selected)
            val today = LocalDate.now()
            val startOfWeek = today
            val endOfWeek = today.plusDays(6)
            selectedDateRange = Pair(CalendarDay.from(startOfWeek.toCalendar()), CalendarDay.from(endOfWeek.toCalendar()))
        }

        tvThisMonth.setOnClickListener {
            resetBackgrounds()
            tvThisMonth.setBackgroundResource(R.drawable.calender_shape_selected)
            val today = LocalDate.now()
            val startOfMonth = today.withDayOfMonth(1)
            val endOfMonth = today.withDayOfMonth(today.lengthOfMonth())
            selectedDateRange = Pair(CalendarDay.from(startOfMonth.toCalendar()), CalendarDay.from(endOfMonth.toCalendar()))
        }

        tvCustomDateRange.setOnClickListener {
            resetBackgrounds(); tvCustomDateRange.setBackgroundResource(R.drawable.calender_shape_selected)
            selectedDateRange = null // user will select manually in calendar
        }

        imgClose = view.findViewById(R.id.imgClose)
        calendarView = view.findViewById(R.id.calendarView)

        calendarView.state().edit()
            .setCalendarDisplayMode(CalendarMode.MONTHS)
            .commit()
        calendarView.selectionMode = MaterialCalendarView.SELECTION_MODE_RANGE
        calendarView.setSelectionColor(Color.TRANSPARENT)

        // Decorate selected dates
        fun decorateDates(dates: List<CalendarDay>) {
            calendarView.removeDecorators()
            if (dates.isNotEmpty()) {
                val first = dates.first()
                val last = dates.last()
                val middle = if (dates.size > 2) dates.subList(1, dates.size - 1) else emptyList()
                if (middle.isNotEmpty()) calendarView.addDecorator(SelectedDayDecorator(middle, requireContext()))
                calendarView.addDecorator(SelectedDayDecorator(listOf(first, last), requireContext()))
            }
            calendarView.invalidateDecorators()
        }

        calendarView.setOnDateChangedListener { _, date, selected ->
            if (selected) {
                selectedDateRange = Pair(date, date)
                decorateDates(listOf(date))
                resetBackgrounds()
                tvCustomDateRange.setBackgroundResource(R.drawable.calender_shape_selected)
            }
        }

        calendarView.setOnRangeSelectedListener { _, dates ->
            if (dates.isNotEmpty()) {
                selectedDateRange = Pair(dates.first(), dates.last())
                decorateDates(dates)
                resetBackgrounds()
                tvCustomDateRange.setBackgroundResource(R.drawable.calender_shape_selected)
            }
        }

        imgClose.setOnClickListener { dialog?.dismiss() }

        // Track selected location
        var selectedLocation: String? = null

// Add location buttons dynamically
        filterList.forEach { filterName ->
            val textView = TextView(context).apply {
                text = filterName
                typeface = ResourcesCompat.getFont(context, R.font.poppins_regular)
                setTextSize(TypedValue.COMPLEX_UNIT_PX, context.resources.getDimension(R.dimen.textSize))
                setBackgroundResource(R.drawable.calender_shape)
                val hPadding = context.resources.getDimensionPixelSize(R.dimen.paddingHorixontal)
                val vPadding = context.resources.getDimensionPixelSize(R.dimen.paddingVertical)
                setPadding(hPadding, vPadding, hPadding, vPadding)

                setOnClickListener {
                    // Reset previous selection
                    for (i in 0 until filterContainer.childCount) {
                        filterContainer.getChildAt(i).setBackgroundResource(R.drawable.calender_shape)
                    }
                    // Select current
                    setBackgroundResource(R.drawable.calender_shape_selected)
                    selectedLocation = filterName
                }
            }
            val color = ResourcesCompat.getColor(context?.resources, R.color.black, null)
            textView.setTextColor(color)

            val params = FlexboxLayout.LayoutParams(FlexboxLayout.LayoutParams.WRAP_CONTENT, FlexboxLayout.LayoutParams.WRAP_CONTENT)
            val hMargin = context?.resources?.getDimensionPixelSize(R.dimen.marginHorixontal)
            val vMargin = context?.resources?.getDimensionPixelSize(R.dimen.marginVertical)
            params.setMargins(hMargin ?: 0, vMargin ?: 0, hMargin ?: 0, vMargin ?: 0)
            textView.layoutParams = params
            filterContainer.addView(textView)
        }

        val editLocation = view.findViewById<EditText>(R.id.editSearchLocation)
        editLocation.setOnFocusChangeListener { v, hasFocus ->
            if (hasFocus) {
                editLocation.setBackgroundResource(R.drawable.calender_shape_selected)
            } else if (editLocation.text.isBlank() && selectedLocation == null) {
                editLocation.setBackgroundResource(R.drawable.calender_shape)
            }
        }


        // Apply filter button
        btnFilter.setOnClickListener {
            val locationInput = view.findViewById<EditText>(R.id.editSearchLocation).text.toString()
                .takeIf { it.isNotBlank() }
            val finalLocation = locationInput ?: selectedLocation
            filterListener?.onFilterApplied(selectedDateRange, finalLocation, null)
        }

        // Clear button
        btnClear.setOnClickListener {
            // Reset date selection
            selectedDateRange = null
            calendarView.clearSelection()
            calendarView.removeDecorators()
            calendarView.invalidateDecorators()

            // Reset date shortcuts
            dateOptions.forEach { it.setBackgroundResource(R.drawable.calender_shape) }

            // Clear location input
            view.findViewById<EditText>(R.id.editSearchLocation)?.setText("")
            selectedLocation = null

            // Reset location buttons
            for (i in 0 until filterContainer.childCount) {
                filterContainer.getChildAt(i).setBackgroundResource(R.drawable.calender_shape)
            }

            // Notify listener with cleared date & location
            filterListener?.onFilterApplied(null, null, null)
        }

        return view
    }

    override fun getTheme(): Int = R.style.BottomSheetDialogTheme

    override fun onStart() {
        super.onStart()
        val dialog = dialog as? BottomSheetDialog
        dialog?.let {
            val bottomSheet = it.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
            bottomSheet?.let { sheet ->
                val behavior = BottomSheetBehavior.from(sheet)
                sheet.layoutParams.height = ViewGroup.LayoutParams.MATCH_PARENT
                behavior.state = BottomSheetBehavior.STATE_EXPANDED
                behavior.skipCollapsed = true
            }
        }
    }

}
