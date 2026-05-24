package com.netratechnosys.adminhive.Activity

import android.content.Context
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.netratechnosys.adminhive.Adapter.EventNameAdapter
import com.netratechnosys.adminhive.R
import com.netratechnosys.eventhive.Database.SupabaseHolder
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray

class EventNameBottomsheetActivity : BottomSheetDialogFragment() {

    interface OnEventSelectedListener {
        fun onEventSelected(eventName: String)
    }

    private var listener: OnEventSelectedListener? = null
    private lateinit var recyclerView: RecyclerView

    override fun onAttach(context: Context) {
        super.onAttach(context)
        listener = context as? OnEventSelectedListener
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.activity_event_name_bottomsheet, container, false)

        recyclerView = view.findViewById(R.id.eventNames)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        view.findViewById<ImageView>(R.id.btnClose).setOnClickListener {
            dismiss()
        }

        fetchEventNames()
        return view
    }

    private fun fetchEventNames() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = SupabaseHolder.client.postgrest["add_event"].select()
                val jsonArray = JSONArray(response.data.toString())

                val names = mutableListOf<String>()
                for (i in 0 until jsonArray.length()) {
                    names.add(jsonArray.getJSONObject(i).getString("name"))
                }

                withContext(Dispatchers.Main) {
                    recyclerView.adapter = EventNameAdapter(names) { selectedName ->
                        listener?.onEventSelected(selectedName)
                        dismiss()
                    }
                }
            } catch (e: Exception) {
                Log.e("DEBUG", "Error fetching event names", e)
            }
        }
    }
}
