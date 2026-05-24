package com.netratechnosys.adminhive.Fragment

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.netratechnosys.adminhive.Activity.ChatActivity
import com.netratechnosys.adminhive.Adapter.AdminChatListAdapter
import com.netratechnosys.adminhive.Model.AdminChatUser
import com.netratechnosys.adminhive.Model.ChatMessageResponse
import com.netratechnosys.adminhive.Model.UserResponse
import com.netratechnosys.adminhive.R
import com.netratechnosys.eventhive.Database.SupabaseHolder
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.realtime.selectAsFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.util.UUID

class AdminChatListFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: AdminChatListAdapter
    private val chatUsers = mutableListOf<AdminChatUser>()
    private val adminId = UUID.fromString(R.string.admin_id.toString())

    private val TAG = "AdminChatListFragment"

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_admin_chat_list, container, false)
        recyclerView = view.findViewById(R.id.rvAdminChatUsers)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        adapter = AdminChatListAdapter(chatUsers) { user ->
            openChat(user)
        }
        recyclerView.adapter = adapter

        fetchChatUsers()
        subscribeToMessages() // realtime subscription

        return view
    }

    private fun fetchChatUsers() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Log.d(TAG, "Fetching chat messages...")
                val messages = SupabaseHolder.client
                    .from("chat_messages")
                    .select()
                    .decodeList<ChatMessageResponse>()

                Log.d(TAG, "Total messages fetched: ${messages.size}")

                val userMap = mutableMapOf<String, AdminChatUser>()

                // Fetch all users as proper serializable objects
                Log.d(TAG, "Fetching all users...")
                val usersList = SupabaseHolder.client
                    .from("users")
                    .select()
                    .decodeList<UserResponse>()

                Log.d(TAG, "Total users fetched: ${usersList.size}")
                val usersById = usersList.associateBy { it.id }

                for (msg in messages) {
                    val otherUserId = if (msg.sender_id == adminId.toString()) msg.receiver_id else msg.sender_id
                    val msgTime = Instant.parse(msg.created_at)

                    val userDetails = usersById[otherUserId]
                    val fullName = if (userDetails != null) {
                        "${userDetails.fname} ${userDetails.lname}".trim()
                    } else "User"
                    val profileUrl = userDetails?.profile_url

                    if (!userMap.containsKey(otherUserId)) {
                        userMap[otherUserId] = AdminChatUser(
                            userId = UUID.fromString(otherUserId),
                            name = fullName.ifEmpty { "User" },
                            profileUrl = profileUrl,
                            lastMessage = msg.message_text,
                            lastMessageTime = msgTime.toString()
                        )
                        Log.d(TAG, "Added new user: $fullName ($otherUserId)")
                    } else {
                        val existing = userMap[otherUserId]!!
                        val existingTime = Instant.parse(existing.lastMessageTime)
                        if (msgTime.isAfter(existingTime)) {
                            userMap[otherUserId] = existing.copy(
                                lastMessage = msg.message_text,
                                lastMessageTime = msgTime.toString()
                            )
                            Log.d(TAG, "Updated last message for user: $fullName ($otherUserId)")
                        }
                    }
                }

                val sortedUsers = userMap.values.sortedByDescending { Instant.parse(it.lastMessageTime) }
                Log.d(TAG, "Total chat users after processing: ${sortedUsers.size}")

                withContext(Dispatchers.Main) {
                    chatUsers.clear()
                    chatUsers.addAll(sortedUsers)
                    adapter.notifyDataSetChanged()
                    Log.d(TAG, "Adapter updated with ${chatUsers.size} users")
                }

            } catch (e: Exception) {
                Log.e(TAG, "Error fetching chat users", e)
            }
        }
    }

    @OptIn(SupabaseExperimental::class)
    private fun subscribeToMessages() {
        SupabaseHolder.client.from("chat_messages")
            .selectAsFlow(primaryKey = ChatMessageResponse::id) // <-- pass KProperty1
            .onEach { messages ->
                // This list updates whenever there’s a new INSERT, UPDATE, or DELETE
                handleRealtimeChatMessages(messages)
            }
            .launchIn(CoroutineScope(Dispatchers.IO))
    }

    private fun handleRealtimeChatMessages(messages: List<ChatMessageResponse>) {
        CoroutineScope(Dispatchers.IO).launch {
            // Fetch all users once (or maintain a cache)
            val usersList = SupabaseHolder.client
                .from("users")
                .select()
                .decodeList<UserResponse>()
            val usersById = usersList.associateBy { it.id }

            val userMap = mutableMapOf<String, AdminChatUser>()

            messages.sortedByDescending { Instant.parse(it.created_at) }
                .forEach { msg ->
                    val otherUserId = if (msg.sender_id == adminId.toString())
                        msg.receiver_id else msg.sender_id

                    val userDetails = usersById[otherUserId]
                    val fullName = userDetails?.let { "${it.fname} ${it.lname}".trim() } ?: "User"
                    val profileUrl = userDetails?.profile_url

                    val existing = userMap[otherUserId]

                    if (existing == null) {
                        userMap[otherUserId] = AdminChatUser(
                            userId = UUID.fromString(otherUserId),
                            name = fullName.ifEmpty { "User" },
                            profileUrl = profileUrl,
                            lastMessage = msg.message_text,
                            lastMessageTime = msg.created_at
                        )
                    } else {
                        val msgTime = Instant.parse(msg.created_at)
                        val existingTime = Instant.parse(existing.lastMessageTime)
                        if (msgTime.isAfter(existingTime)) {
                            userMap[otherUserId] = existing.copy(
                                lastMessage = msg.message_text,
                                lastMessageTime = msg.created_at
                            )
                        }
                    }
                }

            withContext(Dispatchers.Main) {
                chatUsers.clear()
                chatUsers.addAll(userMap.values.sortedByDescending { Instant.parse(it.lastMessageTime) })
                adapter.notifyDataSetChanged()
            }
        }
    }

    private fun openChat(user: AdminChatUser) {
        Log.d(TAG, "Opening chat with user: ${user.name} (${user.userId})")
        val intent = Intent(requireContext(), ChatActivity::class.java).apply {
            putExtra("USER_ID", user.userId.toString())
            putExtra("USER_NAME", user.name)
            putExtra("USER_PROFILE_URL", user.profileUrl)
        }
        startActivity(intent)
    }
}
