package com.netratechnosys.eventhive.Fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.netratechnosys.eventhive.Model.GetEvent
import com.netratechnosys.eventhive.R
import java.text.SimpleDateFormat
import java.util.*

class ScheduleBottomSheetFragment : BottomSheetDialogFragment() {

    private var event: GetEvent? = null // nullable for safety

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        event = arguments?.getParcelable("event") // get event from arguments
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.bottom_sheet_schedule_and_timeline, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val btnClose = view.findViewById<ImageView>(R.id.btnClose)
        btnClose.setOnClickListener { dismiss() }

        // IDs from your XML
        val dateText = view.findViewById<TextView>(R.id.dateText)
        val timelineTitle1 = view.findViewById<TextView>(R.id.timelineTitle1)
        val timelineTime1 = view.findViewById<TextView>(R.id.timelineTime1)
        val timelineTitle2 = view.findViewById<TextView>(R.id.timelineTitle2)
        val timelineTime2 = view.findViewById<TextView>(R.id.timelineTime2)
        val timelineTitle3 = view.findViewById<TextView>(R.id.timelineTitle3)
        val timelineTime3 = view.findViewById<TextView>(R.id.timelineTime3)

        event?.let { ev ->
            val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.getDefault())
            val displayFormatter = SimpleDateFormat("EEE, dd MMM, h:mm a", Locale.getDefault())
            val timeFormatter = SimpleDateFormat("h:mm a", Locale.getDefault())

            try {
                val startDate = isoFormatter.parse(ev.start_date_time)
                val endDate = isoFormatter.parse(ev.end_date_time)

                if (startDate != null && endDate != null) {
                    // Main date-time display (Start - End)
                    dateText.text = "${displayFormatter.format(startDate)} - ${displayFormatter.format(endDate)}"

                    // Timeline 1: Gates open 30 minutes before start
                    val calendar = Calendar.getInstance()
                    calendar.time = startDate
                    calendar.add(Calendar.MINUTE, -30)
                    timelineTime1.text = timeFormatter.format(calendar.time)
                    timelineTitle1.text = "Gates open"

                    // Timeline 2: Event starts
                    timelineTime2.text = timeFormatter.format(startDate)
                    timelineTitle2.text = "Event starts"

                    // Timeline 3: Event ends
                    timelineTime3.text = timeFormatter.format(endDate)
                    timelineTitle3.text = "Event ends"
                }
            } catch (e: Exception) {
                e.printStackTrace()
                // fallback if parsing fails
                timelineTime1.text = ev.start_date_time
                timelineTime2.text = ev.start_date_time
                timelineTime3.text = ev.end_date_time
            }
        }
    }

    companion object {
        fun newInstance(event: GetEvent): ScheduleBottomSheetFragment {
            val fragment = ScheduleBottomSheetFragment()
            val bundle = Bundle()
            bundle.putParcelable("event", event)
            fragment.arguments = bundle
            return fragment
        }
    }
}
