package com.netratechnosys.eventhive.Fragment

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.netratechnosys.eventhive.Activity.EditProfileActivity
import com.netratechnosys.eventhive.Activity.LoginActivity
import com.netratechnosys.eventhive.Activity.MemoryWallActivity
import com.netratechnosys.eventhive.Activity.NotificationActivity
import com.netratechnosys.eventhive.Const
import com.netratechnosys.eventhive.Database.SupabaseHolder
import com.netratechnosys.eventhive.Model.UserProfile
import com.netratechnosys.eventhive.R
import de.hdodenhof.circleimageview.CircleImageView
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.realtime.selectSingleValueAsFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {

    private lateinit var googleSignInClient: GoogleSignInClient

    private lateinit var profileImage: CircleImageView
    private lateinit var uname: TextView
    private lateinit var email: TextView
    private lateinit var btnEditProfile: Button
    private lateinit var rvNotification: LinearLayout
    private lateinit var rvMemories: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize Google Sign-In
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .build()
        googleSignInClient = GoogleSignIn.getClient(requireActivity(), gso)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_profile, container, false)

        val rvLogout: LinearLayout = view.findViewById(R.id.rvLogOut)
        profileImage = view.findViewById(R.id.profile_image)
        uname = view.findViewById(R.id.uname)
        email = view.findViewById(R.id.email)
        btnEditProfile = view.findViewById(R.id.btnEditProfile)
        rvNotification = view.findViewById(R.id.rvNotification)
        rvMemories = view.findViewById(R.id.rvMemories)

        loadUserData()
        subscribeToUserRealtime()

        Log.e("==kuku", "onCreate: " + Const(requireContext()).getCurrentUser())


        rvNotification.setOnClickListener {
            val intent = Intent(requireContext(), NotificationActivity::class.java)
            startActivity(intent)
        }

        btnEditProfile.setOnClickListener {
            lifecycleScope.launch {
                val prefs = requireActivity().getSharedPreferences("MyAppPrefs", 0)
                val userId = prefs.getString("current_user_id", null)

                val user = if (!userId.isNullOrEmpty()) {
                    SupabaseHolder.client
                        .from("users")
                        .select { filter { eq("id", userId) } }
                        .decodeSingleOrNull<UserProfile>()
                } else null

                user?.let {
                    val intent = Intent(requireContext(), EditProfileActivity::class.java)
                    intent.putExtra("user", it)  // pass Parcelable
                    startActivity(intent)
                }
            }
        }

        rvMemories.setOnClickListener {
            val intent = Intent(requireContext(), MemoryWallActivity::class.java)
            startActivity(intent)
        }

        rvLogout.setOnClickListener {

            Const(requireContext()).ShowDialog2("Are You Sure?"){
                // 1️⃣ Clear local session using Const
                Const(requireContext()).clearSession()

                // 2️⃣ Supabase logout
                lifecycleScope.launch {
                    try {
                        SupabaseHolder.client.auth.signOut()
                        SupabaseHolder.client.auth.clearSession()
                    } catch (e: Exception) {
                        Log.e("Logout", e.message ?: "")
                    }

                    // 3️⃣ Google logout
                    googleSignInClient.signOut().addOnCompleteListener {
                        // Optional: revoke access only if you want full disconnection
                        // googleSignInClient.revokeAccess().addOnCompleteListener {

                        // 4️⃣ Navigate to LoginActivity
                        val intent = Intent(requireActivity(), LoginActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                        requireActivity().finish()
                        // }
                    }
                }
            }
        }
        return view
    }

    @OptIn(SupabaseExperimental::class)
    private fun subscribeToUserRealtime() {
        lifecycleScope.launch {
            try {
                val prefs = requireActivity().getSharedPreferences("MyAppPrefs", Context.MODE_PRIVATE)
                val userId = prefs.getString("current_user_id", null) ?: return@launch

                SupabaseHolder.client
                    .from("users")
                    .selectSingleValueAsFlow(UserProfile::id) {  // Primary key
                        // use this property filter — this is the correct lambda DSL
                        UserProfile::id eq userId
                    }
                    .catch { e ->
                        Log.e("RealtimeProfile", "flow error: ${e.message}")
                    }
                    .collect { user ->
                        Log.d("RealtimeProfile", "Update: $user")

                        // Update UI
                        uname.text = "${user.fname} ${user.lname}"
                        email.text = user.email

                        user.profile_url?.let { url ->
                            Glide.with(requireContext())
                                .load(url)
                                .placeholder(R.drawable.ic_user)
                                .error(R.drawable.ic_user)
                                .into(profileImage)
                        }
                    }

            } catch (e: Exception) {
                Log.e("ProfileFragment", "subscribeToUserRealtime: ${e.message}")
            }
        }
    }

    private fun loadUserData() {
        lifecycleScope.launch {
            try {
                // 1) Try Supabase Auth user (Google login)
                val authUser = SupabaseHolder.client.auth.currentUserOrNull()

                if (authUser != null) {
                    // Google/Supabase Auth user
                    email.text = authUser.email ?: ""

                    val meta = authUser.userMetadata
                    uname.text =
                        meta?.get("name")?.toString()
                            ?: meta?.get("full_name")?.toString()
                                    ?: meta?.get("username")?.toString()
                                    ?: "User"

                    return@launch
                }

                // 2) If not auth user -> Normal login (your users table)
                val prefs = requireActivity().getSharedPreferences("MyAppPrefs", 0)
                val userId = prefs.getString("current_user_id", null)
                val savedEmail = prefs.getString("user_email", "")

                email.text = savedEmail ?: ""

                if (!userId.isNullOrEmpty()) {
                    val user = SupabaseHolder.client
                        .from("users")
                        .select {
                            filter { eq("id", userId) }
                        }
                        .decodeSingleOrNull<UserProfile>()

                    uname.text = "${user?.fname} ${user?.lname}" ?: user?.id ?: "User"
                    email.text = user?.email ?: ""

                    // Load profile image using Glide
                    user?.profile_url?.let { url ->
                        Glide.with(requireContext())
                            .load(url)
                            .placeholder(R.drawable.ic_user) // fallback image
                            .error(R.drawable.ic_user)
                            .into(profileImage)
                    }
                }

            } catch (e: Exception) {
                Log.e("ProfileFragment", "loadUserData: ${e.message}")
            }
        }
    }

}
