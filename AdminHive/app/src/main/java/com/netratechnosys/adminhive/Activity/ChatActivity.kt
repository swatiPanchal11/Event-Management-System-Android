package com.netratechnosys.adminhive.Activity

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.netratechnosys.adminhive.Adapter.ChatAdapter
import com.netratechnosys.adminhive.Model.*
import com.netratechnosys.adminhive.R
import com.netratechnosys.adminhive.databinding.ActivityChatBinding
import com.netratechnosys.eventhive.Database.SupabaseHolder
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.realtime.selectAsFlow
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.Serializable
import java.time.Instant
import java.util.*

@Serializable
data class TypingUpdate(val is_typing: Boolean)

@Serializable
data class HeartbeatUpdate(val last_active_at: String, val is_online: Boolean = true)

class ChatActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChatBinding
    private val adminId = UUID.fromString(R.string.admin_id.toString())
    private lateinit var userId: UUID
    private var userName: String? = null
    private var userProfileUrl: String? = null

    private val messages = mutableListOf<ChatMessage>()
    private lateinit var adapter: ChatAdapter
    private var typingJob: Job? = null
    private val typingDelay = 3000L
    private val PICK_IMAGE_REQUEST = 1001
    private val TAG = "adminChat"

    private var heartbeatJob: Job? = null
    private var isCurrentlyTyping = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityChatBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Keyboard handling
        ViewCompat.setOnApplyWindowInsetsListener(binding.chatContainer) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val imeInsets = insets.getInsets(WindowInsetsCompat.Type.ime())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            binding.messageInputContainer.translationY = -imeInsets.bottom.toFloat()
            binding.messageInputContainer.animate().translationY(-imeInsets.bottom.toFloat()).duration = 100
            insets
        }

        // Fetch intent data
        intent.extras?.let {
            userId = UUID.fromString(it.getString("USER_ID")!!)
            userName = it.getString("USER_NAME")
            userProfileUrl = it.getString("USER_PROFILE_URL")
        }

        // Load profile image
        binding.tvUserName.text = userName
        Glide.with(this).load(userProfileUrl ?: R.drawable.ic_user).placeholder(R.drawable.ic_user).into(binding.imgProfile)

        // Initialize RecyclerView
        adapter = ChatAdapter(adminId, messages)
        binding.chatRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.chatRecyclerView.adapter = adapter

        // Back button
        binding.btnBack.setOnClickListener { finish() }

        // Subscribe to realtime presence & messages
        subscribeToUserPresence(userId)
        subscribeToMessages()

        // Fetch existing messages
        fetchMessages()

        // Typing detection
        binding.etMessage.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                sendTypingStatus(s?.isNotEmpty() == true)
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        // Send text message
        binding.btnSend.setOnClickListener {
            val text = binding.etMessage.text.toString().trim()
            if (text.isNotEmpty()) {
                sendMessage(text)
                binding.etMessage.text.clear()
                autoScrollIfNeeded() // ✅ ensures admin seeson their sent message

            }
        }

        // Send image
        binding.btnSendImage.setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK)
            intent.type = "image/*"
            startActivityForResult(intent, PICK_IMAGE_REQUEST)
        }

        // Keyboard scroll
        binding.chatRecyclerView.addOnLayoutChangeListener { _, _, _, _, bottom, _, _, _, oldBottom ->
            if (bottom < oldBottom) binding.chatRecyclerView.scrollToPosition(adapter.itemCount - 1)
        }
    }

    private fun autoScrollIfNeeded() {
        val layoutManager = binding.chatRecyclerView.layoutManager as? LinearLayoutManager ?: return
        val lastVisible = layoutManager.findLastCompletelyVisibleItemPosition()
        if (lastVisible >= messages.size - 2) {
            binding.chatRecyclerView.scrollToPosition(messages.size - 1)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK) {
            val imageUri = data?.data
            if (imageUri != null) {
                uploadImageAndSend(imageUri)
            } else {
                Log.e(TAG, "No image selected")
            }
        }
    }


    // ---------------- Heartbeat ----------------
    private fun startHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = CoroutineScope(Dispatchers.IO).launch {
            while (isActive) {
                try {
                    SupabaseHolder.client.from("users").update(
                        HeartbeatUpdate(last_active_at = Instant.now().toString(), is_online = true)
                    ) { filter { eq("id", adminId.toString()) } }
                    Log.d(TAG, "Heartbeat sent for adminId: $adminId")
                } catch (e: Exception) {
                    Log.e(TAG, "Heartbeat failed", e)
                }
                delay(3000) // 3 sec
            }
        }
    }

    private fun stopHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = null
        Log.d(TAG, "Heartbeat stopped")
    }

    override fun onResume() {
        super.onResume()
        Log.d(TAG, "ChatActivity onResume")
        startHeartbeat()
    }

    override fun onPause() {
        super.onPause()
        Log.d(TAG, "ChatActivity onPause")
        stopHeartbeat()

        // Run Supabase update inside IO coroutine
        CoroutineScope(Dispatchers.IO).launch {
            try {
                SupabaseHolder.client.from("users").update(
                    AdminOfflineUpdate(last_seen = Instant.now().toString())
                ) { filter { eq("id", adminId.toString()) } }
                Log.d(TAG, "Admin marked offline in onPause")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to mark admin offline onPause", e)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        Log.d(TAG, "ChatActivity onStop")
        stopHeartbeat()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                SupabaseHolder.client.from("users").update(
                    AdminOfflineUpdate(last_seen = Instant.now().toString())
                ) { filter { eq("id", adminId.toString()) } }

                Log.d(TAG, "Admin set offline with last_seen updated")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to set admin offline", e)
            }
        }
    }

    // ---------------- Typing ----------------
    private fun sendTypingStatus(isTypingNow: Boolean) {
        typingJob?.cancel()
        if (isTypingNow) {
            if (!isCurrentlyTyping) {
                isCurrentlyTyping = true
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        SupabaseHolder.client.from("users").update(TypingUpdate(true)) { filter { eq("id", adminId.toString()) } }
                        Log.d(TAG, "Typing status sent: true")
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to send typing true", e)
                    }
                }
            }
            typingJob = CoroutineScope(Dispatchers.Main).launch {
                delay(typingDelay)
                isCurrentlyTyping = false
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        SupabaseHolder.client.from("users").update(TypingUpdate(false)) { filter { eq("id", adminId.toString()) } }
                        Log.d(TAG, "Typing status sent: false after debounce")
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to send typing false", e)
                    }
                }
            }
        } else {
            if (isCurrentlyTyping) {
                isCurrentlyTyping = false
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        SupabaseHolder.client.from("users").update(TypingUpdate(false)) { filter { eq("id", adminId.toString()) } }
                        Log.d(TAG, "Typing status sent: false immediately")
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to send typing false immediately", e)
                    }
                }
            }
        }
    }

    // ---------------- User Presence ----------------
    @OptIn(SupabaseExperimental::class)
    private fun subscribeToUserPresence(otherUserId: UUID) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                SupabaseHolder.client
                    .from("users")
                    .selectAsFlow(UserPresence::id)
                    .flowOn(Dispatchers.IO)
                    .collect { list ->
                        val presence = list.firstOrNull { it.id == otherUserId.toString() }
                        presence?.let {
                            Log.d(TAG, "Realtime presence update received for userId: ${otherUserId}")
                            runOnUiThread { updateStatus(it) }
                        }
                    }
            } catch (e: Exception) {
                Log.e(TAG, "User presence subscription failed", e)
            }
        }
    }

    private fun updateStatus(presence: UserPresence) {
        val lastActive = presence.last_active_at?.let { Instant.parse(it) }
        val isOnlineNow = lastActive?.let { java.time.Duration.between(it, Instant.now()).seconds < 10 } ?: false

        val statusText = when {
            presence.is_typing == true -> "Typing..."
            isOnlineNow -> "Online"
            lastActive != null -> formatLastSeen(lastActive)
            else -> "Offline"
        }

        binding.tvUserLastSeen.text = statusText
        Log.d(TAG, "User status updated (V1): $statusText")
    }

    private fun formatLastSeen(lastActive: Instant): String {
        val now = Instant.now()
        val duration = java.time.Duration.between(lastActive, now)
        val minutes = duration.toMinutes()
        val hours = duration.toHours()

        return when {
            minutes < 1 -> "Last seen just now"
            minutes < 60 -> "Last seen $minutes min ago"
            hours < 24 -> "Last seen $hours hr ago"
            else -> "Last seen on ${lastActive.atZone(java.time.ZoneId.systemDefault()).toLocalDate()}"
        }
    }

    // ---------------- Messages ----------------
    private fun fetchMessages() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val data = SupabaseHolder.client.from("chat_messages").select().decodeList<ChatMessageResponse>()
                    .filter {
                        (it.sender_id == adminId.toString() && it.receiver_id == userId.toString()) ||
                                (it.sender_id == userId.toString() && it.receiver_id == adminId.toString())
                    }
                    .sortedBy { it.created_at }

                messages.clear()
                messages.addAll(data.map { it.toChatMessage() })

                Log.d(TAG, "Fetched ${messages.size} messages from server")

                withContext(Dispatchers.Main) {
                    adapter.notifyDataSetChanged()
                    autoScrollIfNeeded()
                    markMessagesAsRead ()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to fetch messages", e)
            }
        }
    }

    private fun markMessagesAsRead() {
        runOnUiThread {
            var changed = false
            messages.replaceAll { msg ->
                if (msg.senderId == userId && !msg.isRead) {
                    changed = true
                    msg.copy(isRead = true)
                } else msg
            }
            if (changed) adapter.notifyDataSetChanged()
            Log.d(TAG, "Marked visible messages as read")
        }
        CoroutineScope(Dispatchers.IO).launch {
            try {
                SupabaseHolder.client.from("chat_messages").update({ set("is_read", true) }) {
                    filter {
                        eq("receiver_id", adminId.toString())
                        eq("sender_id", userId.toString())
                        eq("is_read", false)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to mark messages as read", e)
            }
        }
    }

    @OptIn(SupabaseExperimental::class)
    private fun subscribeToMessages() {
        CoroutineScope(Dispatchers.IO).launch {
            SupabaseHolder.client.from("chat_messages").selectAsFlow(ChatMessageResponse::id)
                .flowOn(Dispatchers.IO)
                .collect { list ->
                    Log.d(TAG, "Realtime message event received")
                    val filtered = list.filter {
                        (it.sender_id == adminId.toString() && it.receiver_id == userId.toString()) ||
                                (it.sender_id == userId.toString() && it.receiver_id == adminId.toString())
                    }.sortedBy { it.created_at }.map { it.toChatMessage() }

                    runOnUiThread {
                        var needScroll = false
                        filtered.forEachIndexed { index, newMsg ->
                            if (index < messages.size) {
                                val oldMsg = messages[index]
                                if (oldMsg.isRead != newMsg.isRead || oldMsg.messageText != newMsg.messageText || oldMsg.messageImage != newMsg.messageImage) {
                                    messages[index] = newMsg
                                    adapter.notifyItemChanged(index)
                                    Log.d(TAG, "Message updated at index $index")
                                }
                            } else {
                                messages.add(newMsg)
                                adapter.notifyItemInserted(messages.size - 1)
                                needScroll = true
                                Log.d(TAG, "New message added at index ${messages.size - 1}")
                            }
                        }
                        if (needScroll) binding.chatRecyclerView.scrollToPosition(messages.size - 1)
                    }
                }
        }
    }

    private fun sendMessage(text: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                SupabaseHolder.client.from("users").update(HeartbeatUpdate(last_active_at = Instant.now().toString())) { filter { eq("id", adminId.toString()) } }
                Log.d(TAG, "Heartbeat updated while sending message")

                val payload = ChatMessageResponse(
                    id = UUID.randomUUID().toString(),
                    sender_id = adminId.toString(),
                    receiver_id = userId.toString(),
                    message_text = text,
                    created_at = Instant.now().toString()
                )
                SupabaseHolder.client.from("chat_messages").insert(payload)
                Log.d(TAG, "Message sent: $text")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to send message", e)
            }
        }
    }

    // ---------------- Image Upload ----------------
    private fun uploadImageAndSend(uri: Uri) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val uuid = UUID.randomUUID().toString()
                val fileName = "chat_$uuid.jpg"
                val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@launch
                SupabaseHolder.client.storage.from("event_images").upload(fileName, bytes) { upsert = true; contentType = io.ktor.http.ContentType.Image.JPEG }
                val publicUrl = SupabaseHolder.client.storage.from("event_images").publicUrl(fileName)
                Log.d(TAG, "Image uploaded: $publicUrl")
                sendImageMessage(publicUrl)
            } catch (e: Exception) {
                Log.e(TAG, "Image upload failed", e)
            }
        }
    }

    private fun sendImageMessage(imageUrl: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                SupabaseHolder.client.from("chat_messages").insert(
                    ChatMessageResponse(
                        id = UUID.randomUUID().toString(),
                        sender_id = adminId.toString(),
                        receiver_id = userId.toString(),
                        message_image = imageUrl,
                        message_type = "image",
                        created_at = Instant.now().toString(),
                        is_read = false
                    )
                )
                Log.d(TAG, "Image message sent: $imageUrl")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to send image message", e)
            }
        }
    }
}