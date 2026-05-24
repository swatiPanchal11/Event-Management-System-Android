package com.netratechnosys.eventhive.Fragment

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.netratechnosys.eventhive.Activity.ChatActivity
import com.netratechnosys.eventhive.R

class ChatFragment : Fragment() {

    private lateinit var adminChatCard: LinearLayout
    private lateinit var tvAdminName: TextView
    private val adminId = "b8a059ee-43ad-411f-8ccc-d97836a05e6a" // Replace with actual admin UUID

    companion object {
        private const val TAG = "ChatFragment"
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.fragment_chat, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adminChatCard = view.findViewById(R.id.adminChatCard)
        tvAdminName = view.findViewById(R.id.tvAdminName)

        // Log that fragment is loaded
        Log.d(TAG, "ChatFragment loaded. Admin ID: $adminId")

        // Click on admin card to open chat activity
        adminChatCard.setOnClickListener {
            Log.d(TAG, "Admin chat card clicked. Opening ChatActivity")

            val intent = Intent(requireContext(), ChatActivity::class.java).apply {
                putExtra("adminId", adminId)
                putExtra("adminName", tvAdminName.text.toString())
            }

            Log.d(TAG, "Intent prepared with adminId: $adminId, adminName: ${tvAdminName.text}")
            startActivity(intent)
        }
    }
}
