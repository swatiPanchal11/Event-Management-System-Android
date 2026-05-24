package com.netratechnosys.eventhive.Fragment

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.netratechnosys.eventhive.Model.GetEvent
import com.netratechnosys.eventhive.R

class VenueBottomSheetFragment : BottomSheetDialogFragment() {

    private lateinit var event: GetEvent

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            event = it.getParcelable("event")!! // Get the event from arguments
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.bottom_sheet_venue, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Close button
        view.findViewById<ImageView>(R.id.btnClose).setOnClickListener {
            dismiss()
        }

        // Set the address dynamically
        val title=view.findViewById<TextView>(R.id.title)
        val addressTextView = view.findViewById<TextView>(R.id.address)
        addressTextView.text = event.location
        title.text=event.name
        val destinationAddress = event.location

        // Get Directions button
        view.findViewById<TextView>(R.id.btnMap).setOnClickListener {
            val gmmIntentUri = Uri.parse(
                "https://www.google.com/maps/dir/?api=1&destination=${Uri.encode(destinationAddress)}&travelmode=driving"
            )
            val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
            mapIntent.setPackage("com.google.android.apps.maps")

            try {
                startActivity(mapIntent)
            } catch (e: ActivityNotFoundException) {
                // Fallback to browser
                startActivity(Intent(Intent.ACTION_VIEW, gmmIntentUri))
            }
        }

        // Share button
        view.findViewById<ImageView>(R.id.btnShare).setOnClickListener {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, destinationAddress)
            }
            startActivity(Intent.createChooser(shareIntent, "Share via"))
        }

        // Copy button
        view.findViewById<ImageView>(R.id.btnCopy).setOnClickListener {
            val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("Venue Address", destinationAddress)
            clipboard.setPrimaryClip(clip)
            Toast.makeText(requireContext(), "Copied to clipboard", Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        fun newInstance(event: GetEvent): VenueBottomSheetFragment {
            val fragment = VenueBottomSheetFragment()
            val bundle = Bundle()
            bundle.putParcelable("event", event)
            fragment.arguments = bundle
            return fragment
        }
    }
}
