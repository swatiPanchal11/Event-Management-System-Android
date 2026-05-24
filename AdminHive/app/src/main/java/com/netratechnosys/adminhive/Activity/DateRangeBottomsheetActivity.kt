package com.netratechnosys.adminhive.ui.bottomsheet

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
import com.netratechnosys.adminhive.Model.DateFilterType
import com.netratechnosys.adminhive.R

class DateRangeBottomsheetActivity : BottomSheetDialogFragment() {

    private lateinit var btnClose: ImageView
    private lateinit var today: TextView
    private lateinit var thisWeek: TextView
    private lateinit var thisMonth: TextView
    private lateinit var thisYear: TextView
    private lateinit var btnClear: TextView

    // ✅ Listener for callbacks
    private var listener: DashboardFilterListener? = null

    fun setListener(listener: DashboardFilterListener) {
        this.listener = listener
        Log.d("DateBottomSheet", "Listener set")
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        Log.d("DateBottomSheet", "onCreateView called")
        return inflater.inflate(
            R.layout.activity_date_range_bottomsheet,
            container,
            false
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        Log.d("DateBottomSheet", "onViewCreated called")

        // 🔗 Bind views
        btnClose = view.findViewById(R.id.btnClose)
        today = view.findViewById(R.id.today)
        thisWeek = view.findViewById(R.id.thisWeek)
        thisMonth = view.findViewById(R.id.thisMonth)
        thisYear = view.findViewById(R.id.thisYear)
        btnClear = view.findViewById(R.id.btnClear)

        // ❌ Close
        btnClose.setOnClickListener {
            Log.d("DateBottomSheet", "Close button clicked")
            dismiss()
        }

        // 📅 Date selections
        today.setOnClickListener { sendDate(DateFilterType.TODAY) }
        thisWeek.setOnClickListener { sendDate(DateFilterType.THIS_WEEK) }
        thisMonth.setOnClickListener { sendDate(DateFilterType.THIS_MONTH) }
        thisYear.setOnClickListener { sendDate(DateFilterType.THIS_YEAR) }

        // 🧹 Clear filter
        btnClear.setOnClickListener {
            Log.d("DateBottomSheet", "Clear button clicked")
            listener?.onClearFilters()
            dismiss()
        }
    }

    private fun sendDate(type: DateFilterType) {
        Log.d("DateBottomSheet", "Date selected: ${type.displayText}") // friendly text
        listener?.onDateFilterSelected(type)
        dismiss()
    }

    override fun onStart() {
        super.onStart()
        Log.d("DateBottomSheet", "onStart called")

        val bottomSheetDialog = dialog as? BottomSheetDialog ?: return
        val bottomSheet =
            bottomSheetDialog.findViewById<View>(
                com.google.android.material.R.id.design_bottom_sheet
            ) ?: return

        val behavior = BottomSheetBehavior.from(bottomSheet)

        // ✅ Half screen height
        val screenHeight = Resources.getSystem().displayMetrics.heightPixels
        behavior.peekHeight = screenHeight / 2

        behavior.state = BottomSheetBehavior.STATE_COLLAPSED
        behavior.isDraggable = true
        behavior.skipCollapsed = false

        Log.d("DateBottomSheet", "Bottom sheet behavior set, peekHeight=$screenHeight/2")
    }
}
