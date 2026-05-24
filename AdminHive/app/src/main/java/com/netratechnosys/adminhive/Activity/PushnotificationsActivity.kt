package com.netratechnosys.adminhive.Activity

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.util.Log
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.netratechnosys.adminhive.Adapter.NotificationAdapter
import com.netratechnosys.adminhive.Const
import com.netratechnosys.adminhive.Fragment.AddNotificationDialog
import com.netratechnosys.adminhive.Model.Notification
import com.netratechnosys.adminhive.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

class PushnotificationsActivity : AppCompatActivity() {

    private lateinit var btnPush: FloatingActionButton
    private lateinit var btnBack: ImageView
    private lateinit var recycleNotifications: RecyclerView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_pushnotifications)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        btnPush = findViewById(R.id.btnPush)
        btnBack = findViewById(R.id.btnBack)
        recycleNotifications = findViewById(R.id.recycleNotifications)

        // Fetch notifications from Supabase
        fetchNotificationsFromDatabase()

        btnBack.setOnClickListener { finish() }

        btnPush.setOnClickListener {
            AddNotificationDialog()
                .show(supportFragmentManager, "AddNotification")
        }

    }

    private fun fetchNotificationsFromDatabase() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val supabaseUrl = "https://ffnzaxoasoehbqkzinld.supabase.co/rest/v1/notifications"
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

                Log.d("SUPABASE", "Fetch notifications: $body")

                val notifications = mutableListOf<Notification>()
                val jsonArray = JSONObject("{\"array\":$body}").getJSONArray("array")

                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    val id = obj.optString("id","")
                    val title = obj.optString("title", "")
                    val message = obj.optString("message", "")
                    // Normalize image URL
                    val imageUrlRaw = obj.optString("image_url", null)
                    val imageUrl = imageUrlRaw?.takeIf { it.isNotBlank() && it != "null" }

                    notifications.add(Notification(id,title, message, imageUrl))
                }

                withContext(Dispatchers.Main) {
                    setupNotificationRecyclerView(notifications)
                }

            } catch (e: Exception) {
                Log.e("SUPABASE", "Error fetching notifications", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@PushnotificationsActivity,
                        "Failed to load notifications",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun setupNotificationRecyclerView(notifications: List<Notification>) {
        val adapter = NotificationAdapter(notifications.toMutableList(), object : NotificationAdapter.OnItemClickListener {
            override fun onDeleteClick(notification: Notification) {
                Const(this@PushnotificationsActivity).ShowDialog2("Are you sure you want to delete this notification?") {
                    // Delete confirmed, call API
                    deleteNotification(notification)
                }
            }
        })

        recycleNotifications.layoutManager = LinearLayoutManager(this)
        recycleNotifications.adapter = adapter

        // ------------------- Add Swipe Logic -------------------
        val itemTouchHelperCallback = object : androidx.recyclerview.widget.ItemTouchHelper.SimpleCallback(
            0, // dragDirs
            androidx.recyclerview.widget.ItemTouchHelper.LEFT // only LEFT swipe
        ) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.adapterPosition
                val notification = adapter.notifications[position]

                if (direction == androidx.recyclerview.widget.ItemTouchHelper.LEFT) {
                    // Swipe left → Delete
                    adapter.listener.onDeleteClick(notification)
                    adapter.notifyItemChanged(position) // reset swipe
                }
            }

            // Limit swipe to 20% of width
            override fun getSwipeThreshold(viewHolder: RecyclerView.ViewHolder): Float {
                return 0.2f // 20% of item width
            }

            override fun onChildDraw(
                c: Canvas,
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                dX: Float,
                dY: Float,
                actionState: Int,
                isCurrentlyActive: Boolean
            ) {
                val itemView = viewHolder.itemView
                val background = ColorDrawable()
                val icon: Drawable?
                val iconMargin = (itemView.height - 60) / 2
                val iconTop = itemView.top + iconMargin
                val iconBottom = iconTop + 60

                // Restrict dX to max -30% of width
                val maxSwipe = -0.2f * itemView.width
                val limitedDx = dX.coerceAtLeast(maxSwipe)

                if (limitedDx < 0) { // Swiping left
                    background.color = Color.RED
                    background.setBounds(
                        (itemView.right + limitedDx).toInt(),
                        itemView.top,
                        itemView.right,
                        itemView.bottom
                    )
                    icon = ContextCompat.getDrawable(recyclerView.context, R.drawable.ic_delete)
                    icon?.setBounds(
                        itemView.right - 20 - 60,
                        iconTop,
                        itemView.right - 20,
                        iconBottom
                    )
                } else {
                    background.setBounds(0, 0, 0, 0)
                    icon = null
                }

                background.draw(c)
                icon?.draw(c)

                super.onChildDraw(c, recyclerView, viewHolder, limitedDx, dY, actionState, isCurrentlyActive)
            }
        }

        val itemTouchHelper = androidx.recyclerview.widget.ItemTouchHelper(itemTouchHelperCallback)
        itemTouchHelper.attachToRecyclerView(recycleNotifications)
    }

    private fun deleteNotification(notification: Notification) {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val supabaseUrl =
                    "https://ffnzaxoasoehbqkzinld.supabase.co/rest/v1/notifications?id=eq.${notification.id}"
                val apikey = getString(R.string.supabase_anon_key)

                val request = Request.Builder()
                    .url(supabaseUrl)
                    .delete() // DELETE method
                    .addHeader("apikey", apikey)
                    .addHeader("Authorization", "Bearer $apikey")
                    .addHeader("Content-Type", "application/json")
                    .build()

                val client = OkHttpClient()
                val response = client.newCall(request).execute()

                if (response.isSuccessful) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            this@PushnotificationsActivity,
                            "Notification deleted",
                            Toast.LENGTH_SHORT
                        ).show()

                        // Remove notification from RecyclerView
                        removeNotificationFromList(notification)
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            this@PushnotificationsActivity,
                            "Failed to delete notification",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            } catch (e: Exception) {
                Log.e("SUPABASE", "Error deleting notification", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@PushnotificationsActivity,
                        "Error occurred while deleting",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun removeNotificationFromList(notification: Notification) {
        val adapter = recycleNotifications.adapter as? NotificationAdapter ?: return

        val position = adapter.notifications.indexOf(notification)
        if (position != -1) {
            adapter.notifications.removeAt(position)
            adapter.notifyItemRemoved(position)
        }
    }

}