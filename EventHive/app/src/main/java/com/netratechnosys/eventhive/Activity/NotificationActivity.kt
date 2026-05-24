package com.netratechnosys.eventhive.Activity

import android.os.Bundle
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.netratechnosys.eventhive.Adapter.NotificationAdapter
import com.netratechnosys.eventhive.Model.Notification
import com.netratechnosys.eventhive.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray

class NotificationActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var btnBack: ImageView
    private lateinit var adapter: NotificationAdapter
    private val notificationsList = mutableListOf<Notification>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_notification)

        // Apply system bars padding
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        btnBack=findViewById(R.id.btnBack)

        btnBack.setOnClickListener { finish() }

        // Initialize RecyclerView
        recyclerView = findViewById(R.id.recycleNotifications)
        adapter = NotificationAdapter(notificationsList)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        // Back button
        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }

        // Fetch notifications
        fetchNotificationsFromDatabase()
    }

    private fun fetchNotificationsFromDatabase() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val supabaseUrl =
                    "https://ffnzaxoasoehbqkzinld.supabase.co/rest/v1/notifications?order=created_at.desc"
                val apikey = getString(R.string.supabase_anon_key)

                val request = Request.Builder()
                    .url(supabaseUrl)
                    .get()
                    .addHeader("apikey", apikey)
                    .addHeader("Authorization", "Bearer $apikey")
                    .addHeader("Content-Type", "application/json")
                    .build()

                val client = OkHttpClient()
                val response = client.newCall(request).execute()
                val body = response.body?.string() ?: "[]"

                val jsonArray = JSONArray(body)
                val tempList = mutableListOf<Notification>()

                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    val id = obj.optString("id", "")
                    val title = obj.optString("title", "No Title")
                    val message = obj.optString("message", "")
                    val imagePath = obj.optString("image_url", null)

                    // Convert storage path to public URL
                    val imageUrl = imagePath?.takeIf { it.isNotBlank() && it != "null" }?.let {
                        "https://ffnzaxoasoehbqkzinld.supabase.co/storage/v1/object/public/event_images/$it"
                    }

                    tempList.add(Notification(id, title, message, imageUrl))
                }

                withContext(Dispatchers.Main) {
                    notificationsList.clear()
                    notificationsList.addAll(tempList)
                    adapter.notifyDataSetChanged()
                }

            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@NotificationActivity,
                        "Failed to load notifications",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }
}
