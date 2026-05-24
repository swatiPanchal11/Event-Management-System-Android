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

class AboutEventBottomSheet : BottomSheetDialogFragment() {

    private lateinit var event: GetEvent

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            event = it.getParcelable("event")!! // get event from arguments
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.bottom_sheet_read_all, container, false)

        val eventDescription = view.findViewById<TextView>(R.id.eventDescription)
        val btnClose = view.findViewById<ImageView>(R.id.btnClose)
        val eventTitle =view.findViewById<TextView>(R.id.eventTitle)

        if(event.event_type=="Tech"){
            eventTitle.text = "\uD83D\uDCBB ${event.name}"
        }else if(event.event_type=="Music"){
            eventTitle.text = "\uD83C\uDFB5 ${event.name}"
        }else if(event.event_type=="Art"){
            eventTitle.text = "\uD83C\uDFA8 ${event.name}"
        }else if(event.event_type=="Travel"){
            eventTitle.text= "✈\uFE0F ${event.name}"
        }else{
            eventTitle.text= "⚽ ${event.name}"
        }

        eventDescription.text=event.description

        // Close button
        btnClose.setOnClickListener {
            dismiss()
        }

        return view
    }

    companion object {
        fun newInstance(event: GetEvent): AboutEventBottomSheet {
            val fragment = AboutEventBottomSheet()
            val bundle = Bundle()
            bundle.putParcelable("event", event)
            fragment.arguments = bundle
            return fragment
        }
    }
}
