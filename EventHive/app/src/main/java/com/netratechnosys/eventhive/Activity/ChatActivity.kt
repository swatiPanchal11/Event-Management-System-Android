package com.netratechnosys.eventhive.Activity

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.netratechnosys.eventhive.Adapter.ChatAdapter
import com.netratechnosys.eventhive.Const
import com.netratechnosys.eventhive.Database.SupabaseHolder
import com.netratechnosys.eventhive.Model.*
import com.netratechnosys.eventhive.databinding.ActivityChatBinding
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.realtime.selectAsFlow
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.flowOn
import java.time.Instant
import java.util.*

class ChatActivity : AppCompatActivity() {
    private var messagesJob: Job? = null

    private lateinit var binding: ActivityChatBinding
    private lateinit var currentUserId: UUID
    private lateinit var adminId: UUID

    private val messages = mutableListOf<ChatMessage>()
    private lateinit var adapter: ChatAdapter

    private val TAG = "UserChat"
    private val PICK_IMAGE_REQUEST = 1001

    private var typingJob: Job? = null
    private var heartbeatJob: Job? = null
    private var isTyping = false

    private val typingTimeout = 5000L  // 5s debounce
    private val autoScrollThreshold = 2 // last 2 messages considered bottom

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityChatBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        // -------------------- IDs --------------------
        val adminIdStr = intent.getStringExtra("adminId")
        if (adminIdStr.isNullOrBlank()) {
            Log.e(TAG, "adminId missing in intent")
            Toast.makeText(this, "Admin not found", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        adminId = UUID.fromString(adminIdStr)

        val const = Const(this)
        val userIdStr = const.getCurrentUserId()
        if (userIdStr.isNullOrBlank()) {
            Log.e(TAG, "User not logged in")
            Toast.makeText(this, "Please login again", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        currentUserId = UUID.fromString(userIdStr)

        Log.d(TAG, "Initialized IDs -> adminId: $adminId, currentUserId: $currentUserId")
        Log.d(TAG, "Admin name: ${intent.getStringExtra("adminName")}")

        // -------------------- RecyclerView --------------------
        adapter = ChatAdapter(currentUserId, messages)
        binding.chatRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.chatRecyclerView.adapter = adapter

        binding.chatRecyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(rv, dx, dy)
                markVisibleMessagesAsRead()
            }
        })

        // -------------------- Send --------------------
        binding.btnSend.setOnClickListener {
            val text = binding.etMessage.text.toString().trim()
            if (text.isNotEmpty()) {
                sendMessage(text)
                binding.etMessage.text.clear()
                autoScrollIfNeeded()
            }
        }

        binding.btnSendImage.setOnClickListener {
            startActivityForResult(Intent(Intent.ACTION_PICK).apply { type = "image/*" }, PICK_IMAGE_REQUEST)
        }

        binding.etMessage.addTextChangedListener(object : TextWatcher {
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                handleTyping(s?.isNotEmpty() == true)
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun afterTextChanged(s: Editable?) {}
        })

        // -------------------- Initial load --------------------
        fetchMessages()
        subscribeToMessages()
        subscribeToAdminPresence()
    }

    // -------------------- Typing --------------------
    private fun handleTyping(typing: Boolean) {
        typingJob?.cancel()
        if (typing && !isTyping) {
            isTyping = true
            updateTyping(true)
        }

        if (typing) {
            typingJob = lifecycleScope.launch {
                delay(typingTimeout)
                isTyping = false
                updateTyping(false)
            }
        } else if (isTyping) {
            isTyping = false
            updateTyping(false)
        }
    }

    private fun updateTyping(value: Boolean) = lifecycleScope.launch(Dispatchers.IO) {
        try {
            SupabaseHolder.client.from("users")
                .update(UserPresenceUpdate(is_typing = value)) { filter { eq("id", currentUserId.toString()) } }
            Log.d(TAG, "Typing status updated: $value")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update typing", e)
        }
    }

    // -------------------- Presence --------------------
    @OptIn(SupabaseExperimental::class)
    private fun subscribeToAdminPresence() = lifecycleScope.launch(Dispatchers.IO) {
        SupabaseHolder.client.from("users")
            .selectAsFlow(UserPresence::id)
            .flowOn(Dispatchers.IO)
            .collect { list ->
                list.firstOrNull { it.id == adminId.toString() }?.let {
                    runOnUiThread { updateAdminStatus(it) }
                }
            }
    }

    private fun updateAdminStatus(presence: UserPresence) {
        val lastActive = presence.last_active_at?.let { Instant.parse(it) }
        val isOnline = lastActive?.let { java.time.Duration.between(it, Instant.now()).seconds < 10 } ?: false

        val statusText = when {
            presence.is_typing == true -> "Typing..."
            isOnline -> "Online"
            lastActive != null -> getLastSeenText(lastActive)
            else -> "Offline"
        }

        binding.tvAdminLastSeen.text = statusText
        Log.d(TAG, "User status updated (V2): $statusText")
    }

    private fun getLastSeenText(lastActive: Instant): String {
        val now = Instant.now()
        val duration = java.time.Duration.between(lastActive, now)

        return when {
            duration.toMinutes() < 1 -> "Last seen just now"
            duration.toMinutes() < 60 -> "Last seen ${duration.toMinutes()} min ago"
            duration.toHours() < 24 -> "Last seen ${duration.toHours()} hr ago"
            else -> "Last seen on ${lastActive.atZone(java.time.ZoneId.systemDefault()).toLocalDate()}"
        }
    }

    // -------------------- Heartbeat --------------------
    private fun startHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = lifecycleScope.launch(Dispatchers.IO) {
            while (isActive) {
                try {
                    SupabaseHolder.client.from("users")
                        .update(UserPresenceUpdate(is_online = true, last_active_at = Instant.now().toString())) {
                            filter { eq("id", currentUserId.toString()) }
                        }
                    Log.d(TAG, "Heartbeat sent")
                } catch (e: Exception) {
                    Log.e(TAG, "Heartbeat failed", e)
                }
                delay(3000)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        Log.d(TAG, "ChatActivity onStart")
        startHeartbeat()
    }

    override fun onStop() {
        super.onStop()
        heartbeatJob?.cancel()

        // Independent coroutine for offline update
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching {
                SupabaseHolder.client.from("users")
                    .update(UserPresenceUpdate(is_online = false, is_typing = false, last_seen = Instant.now().toString())) {
                        filter { eq("id", currentUserId.toString()) }
                    }
                Log.d(TAG, "User offline updated")
            }.onFailure { e ->
                if (e !is CancellationException) Log.e(TAG, "Failed to set offline", e)
            }
        }

        messagesJob?.cancel()
    }

    // -------------------- Messages --------------------
    private fun fetchMessages() = lifecycleScope.launch(Dispatchers.IO) {
        try {
            val data = SupabaseHolder.client.from("chat_messages")
                .select().decodeList<ChatMessageResponse>()
                .filter {
                    (it.sender_id == currentUserId.toString() && it.receiver_id == adminId.toString()) ||
                            (it.sender_id == adminId.toString() && it.receiver_id == currentUserId.toString())
                }
                .sortedBy { it.created_at }

            messages.clear()
            messages.addAll(data.map { it.toChatMessage() })
            Log.d(TAG, "Fetched ${messages.size} messages from server")

            runOnUiThread {
                adapter.notifyDataSetChanged()
                autoScrollIfNeeded()
                markVisibleMessagesAsRead()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch messages", e)
        }
    }

    @OptIn(SupabaseExperimental::class)
    private fun subscribeToMessages() {
        messagesJob?.cancel()
        messagesJob = lifecycleScope.launch(Dispatchers.IO) {
            SupabaseHolder.client.from("chat_messages")
                .selectAsFlow(ChatMessageResponse::id)
                .flowOn(Dispatchers.IO)
                .collect {
                    Log.d(TAG, "Realtime message event received, fetching messages")
                    fetchMessages()
                }
        }
    }

    private fun sendMessage(text: String) = lifecycleScope.launch(Dispatchers.IO) {
        try {
            SupabaseHolder.client.from("chat_messages").insert(
                ChatMessageResponse(
                    id = UUID.randomUUID().toString(),
                    sender_id = currentUserId.toString(),
                    receiver_id = adminId.toString(),
                    message_text = text,
                    message_type = "text",
                    created_at = Instant.now().toString()
                )
            )
            Log.d(TAG, "Message sent: $text")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send message", e)
        }
    }

    private fun autoScrollIfNeeded() {
        val layoutManager = binding.chatRecyclerView.layoutManager as? LinearLayoutManager ?: return
        val lastVisible = layoutManager.findLastCompletelyVisibleItemPosition()
        if (lastVisible >= messages.size - autoScrollThreshold - 1) {
            binding.chatRecyclerView.scrollToPosition(messages.size - 1)
            Log.d(TAG, "Auto-scrolled to bottom")
        }
    }

    private fun markVisibleMessagesAsRead() {
        val layoutManager = binding.chatRecyclerView.layoutManager as? LinearLayoutManager ?: return
        val first = layoutManager.findFirstVisibleItemPosition()
        val last = layoutManager.findLastVisibleItemPosition()
        if (first == RecyclerView.NO_POSITION || last == RecyclerView.NO_POSITION) return

        var updated = false
        val visibleMessages = messages.subList(first, last + 1)
        visibleMessages.forEachIndexed { idx, msg ->
            if (msg.senderId == adminId && !msg.isRead) {
                messages[first + idx] = msg.copy(isRead = true)
                updated = true
            }
        }

        if (updated) {
            adapter.notifyDataSetChanged()
            lifecycleScope.launch(Dispatchers.IO) {
                try {
                    SupabaseHolder.client.from("chat_messages")
                        .update({ set("is_read", true) }) {
                            filter {
                                eq("receiver_id", currentUserId.toString())
                                eq("sender_id", adminId.toString())
                                eq("is_read", false)
                            }
                        }
                    Log.d(TAG, "Marked visible messages as read")
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to mark messages as read", e)
                }
            }
        }
    }

    // -------------------- Images --------------------
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK) {
            data?.data?.let { uploadImage(it) }
        }
    }

    private fun uploadImage(uri: Uri) = lifecycleScope.launch(Dispatchers.IO) {
        try {
            val bytes = contentResolver.openInputStream(uri)?.readBytes() ?: return@launch
            val fileName = "chat_${UUID.randomUUID()}.jpg"
            val bucket = SupabaseHolder.client.storage.from("event_images")
            bucket.upload(fileName, bytes) { upsert = true; contentType = ContentType.Image.JPEG }
            val url = bucket.publicUrl(fileName)
            sendImageMessage(url)
            Log.d(TAG, "Image uploaded & sent: $url")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to upload image", e)
        }
    }

    private fun sendImageMessage(url: String) = lifecycleScope.launch(Dispatchers.IO) {
        try {
            SupabaseHolder.client.from("chat_messages").insert(
                ChatMessageResponse(
                    id = UUID.randomUUID().toString(),
                    sender_id = currentUserId.toString(),
                    receiver_id = adminId.toString(),
                    message_image = url,
                    message_type = "image",
                    created_at = Instant.now().toString()
                )
            )
            Log.d(TAG, "Image message sent: $url")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send image message", e)
        }
    }
}
