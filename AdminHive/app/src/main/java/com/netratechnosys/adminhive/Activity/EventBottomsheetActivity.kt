package com.netratechnosys.adminhive.Activity

import android.content.res.Resources
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.netratechnosys.adminhive.Model.DashboardFilterListener
import com.netratechnosys.adminhive.R

class EventBottomsheetActivity : BottomSheetDialogFragment() {

    private lateinit var btnClose: ImageView
    private lateinit var music: TextView
    private lateinit var art: TextView
    private lateinit var travel: TextView
    private lateinit var tech: TextView
    private lateinit var sports: TextView
    private lateinit var btnClear: TextView

    // ✅ Listener for callbacks
    private var listener: DashboardFilterListener? = null

    fun setListener(listener: DashboardFilterListener) {
        this.listener = listener
        Log.d("EventBottomSheet", "Listener set")
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        Log.d("EventBottomSheet", "onCreateView called")
        return inflater.inflate(
            R.layout.activity_event_bottomsheet,
            container,
            false
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        Log.d("EventBottomSheet", "onViewCreated called")

        // 🔗 Bind views
        btnClose = view.findViewById(R.id.btnClose)
        music = view.findViewById(R.id.music)
        art = view.findViewById(R.id.art)
        travel = view.findViewById(R.id.travel)
        tech = view.findViewById(R.id.tech)
        sports = view.findViewById(R.id.sports)
        btnClear = view.findViewById(R.id.btnClear)

        // ❌ Close
        btnClose.setOnClickListener {
            Log.d("EventBottomSheet", "Close button clicked")
            dismiss()
        }

        // 🎯 Event selections
        music.setOnClickListener { sendEvent("Music") }
        art.setOnClickListener { sendEvent("Art") }
        travel.setOnClickListener { sendEvent("Travel") }
        tech.setOnClickListener { sendEvent("Tech") }
        sports.setOnClickListener { sendEvent("Sports") }

        // 🧹 Clear filter
        btnClear.setOnClickListener {
            Log.d("EventBottomSheet", "Clear button clicked")
            listener?.onClearFilters()
            dismiss()
        }
    }

    private fun sendEvent(type: String) {
        Log.d("EventBottomSheet", "Event selected: $type")
        listener?.onEventFilterSelected(type)
        dismiss()
    }

    override fun onStart() {
        super.onStart()
        Log.d("EventBottomSheet", "onStart called")

        val bottomSheetDialog = dialog as? BottomSheetDialog ?: return
        val bottomSheet =
            bottomSheetDialog.findViewById<View>(
                com.google.android.material.R.id.design_bottom_sheet
            ) ?: return

        val behavior = BottomSheetBehavior.from(bottomSheet)
        val screenHeight = Resources.getSystem().displayMetrics.heightPixels
        behavior.peekHeight = screenHeight / 2
        behavior.state = BottomSheetBehavior.STATE_COLLAPSED
        behavior.isDraggable = true
        behavior.skipCollapsed = false

        Log.d("EventBottomSheet", "Bottom sheet behavior set, peekHeight=$screenHeight/2")
    }
}
