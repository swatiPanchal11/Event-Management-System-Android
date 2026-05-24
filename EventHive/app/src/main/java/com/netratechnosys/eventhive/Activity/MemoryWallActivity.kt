package com.netratechnosys.eventhive.Activity

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.netratechnosys.eventhive.Adapter.MemoryAdapter
import com.netratechnosys.eventhive.Database.SupabaseHolder
import com.netratechnosys.eventhive.Model.MemoryModel
import com.netratechnosys.eventhive.R
import com.netratechnosys.eventhive.GridSpacingItemDecoration
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.netratechnosys.eventhive.Const
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MemoryWallActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "mmmmmmm"
    }

    private lateinit var memoryAdapter: MemoryAdapter
    private val memoriesList = mutableListOf<MemoryModel>()

    private var fetchJob: kotlinx.coroutines.Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Log.d(TAG, "onCreate called")

        enableEdgeToEdge()
        setContentView(R.layout.activity_memory_wall)

        // Edge-to-edge padding
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Views
        val recyclerView = findViewById<RecyclerView>(R.id.gridImagesRecycle)
        val btnPush = findViewById<FloatingActionButton>(R.id.btnPush)
        val btnBack = findViewById<ImageView>(R.id.btnBack)

        btnBack.setOnClickListener {
            Log.d(TAG, "Back button clicked -> finish()")
            finish()
        }

        recyclerView.layoutManager = GridLayoutManager(this, 2) // 2 columns

        val spacing = resources.getDimensionPixelSize(R.dimen._8sdp)

// important: remove old decoration if already added (prevents double spacing)
        if (recyclerView.itemDecorationCount > 0) {
            recyclerView.removeItemDecorationAt(0)
        }

// Use spacing only between items (edges handled by RecyclerView padding)
        recyclerView.addItemDecoration(GridSpacingItemDecoration(2, spacing))

// Outer spacing like screenshot
        recyclerView.setPadding(spacing, spacing, spacing, spacing)
        recyclerView.clipToPadding = false

        memoryAdapter = MemoryAdapter(this, memoriesList) { memory ->
            Toast.makeText(this, memory.title, Toast.LENGTH_SHORT).show()
        }
        recyclerView.adapter = memoryAdapter


        Log.d(TAG, "RecyclerView + Adapter initialized")

        // Load memories from Supabase
        startFetchingMemories()

        // FAB click
        btnPush.setOnClickListener {
            Log.d(TAG, "Add memory button clicked -> opening AddMemoryActivity")
            val intent = Intent(this, AddMemoryActivity::class.java)
            startActivity(intent)
        }
    }

    private fun startFetchingMemories() {
        val const = Const(this)
        val currentUserId = const.getCurrentUserId() // get logged-in user ID
        if (currentUserId.isNullOrEmpty()) {
            Log.e(TAG, "No user logged in, cannot fetch memories")
            runOnUiThread {
                Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show()
                // Optionally redirect to login:
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }
            return
        }

        fetchJob = CoroutineScope(Dispatchers.IO).launch {
            while (isActive) {
                try {
                    // Fetch only memories where user_id == currentUserId
                    val memories = SupabaseHolder.client
                        .from("memories")
                        .select {
                            filter {
                                eq("user_id", currentUserId)
                            }
                        }
                        .decodeList<MemoryModel>()

                    // Only update list if something new arrived
                    val newItems = memories.filter { fetched ->
                        memoriesList.none { it.id == fetched.id }
                    }

                    if (newItems.isNotEmpty()) {
                        memoriesList.addAll(newItems)
                        withContext(Dispatchers.Main) {
                            memoryAdapter.notifyItemRangeInserted(
                                memoriesList.size - newItems.size,
                                newItems.size
                            )
                        }
                    }

                } catch (e: Exception) {
                    Log.e(TAG, "fetchMemories loop failed", e)
                }

                kotlinx.coroutines.delay(2000) // 2 seconds
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        fetchJob?.cancel()
    }

}
