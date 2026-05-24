package com.netratechnosys.eventhive.Activity

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.FrameLayout
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.messaging.FirebaseMessaging
import com.netratechnosys.eventhive.Const
import com.netratechnosys.eventhive.Fragment.ChatFragment
import com.netratechnosys.eventhive.Fragment.HomeFragment
import com.netratechnosys.eventhive.Fragment.ProfileFragment
import com.netratechnosys.eventhive.Fragment.TicketsFragment
import com.netratechnosys.eventhive.Model.User
import com.netratechnosys.eventhive.R
import com.netratechnosys.eventhive.databinding.ActivityDashboardBinding
import me.ibrahimsn.lib.SmoothBottomBar

class DashboardActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDashboardBinding
    private lateinit var bottomBar: SmoothBottomBar
    private lateinit var fragment_layout: FrameLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Fetch the currently logged-in user (non-null)
        val currentUser: User = Const(this).requireCurrentUser()
        if (currentUser == null) {
            // Redirect to login/register activity
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        Log.d("session====", "Current user ID: ${currentUser.id}")
        Log.d("session====", "Current user Email: ${currentUser.email}")

        // FCM token registration
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (!task.isSuccessful) {
                Log.w("FCM", "Fetching FCM registration token failed", task.exception)
                return@addOnCompleteListener
            }

            val token = task.result
            Log.d("FCM", "Device token: $token")

            // Save token to Supabase
            currentUser.id?.let { saveTokenToSupabase(it, token) }
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        fragment_layout = findViewById(R.id.fragment_layout)
        bottomBar = findViewById(R.id.bottomBar)

        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_layout, HomeFragment())
            .commit()

        bottomBar.setOnItemSelectedListener { position ->
            val fragment = when (position) {
                0 -> HomeFragment()
                1 -> TicketsFragment()
                2 -> ChatFragment()
                3 -> ProfileFragment()
                else -> HomeFragment()
            }

            supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_layout, fragment)
                .commit()
        }
    }

    override fun onResume() {
        super.onResume()
        HomeFragment()
    }

    private fun saveTokenToSupabase(userId: String, token: String) {
        Thread {
            try {
                val checkUrl = java.net.URL(
                    "https://ffnzaxoasoehbqkzinld.supabase.co/rest/v1/user_devices?user_id=eq.$userId&device_token=eq.$token"
                )
                val checkConnection = checkUrl.openConnection() as java.net.HttpURLConnection
                checkConnection.setRequestProperty("apikey", getString(R.string.supabase_anon_key))
                checkConnection.setRequestProperty(
                    "Authorization",
                    "Bearer ${getString(R.string.supabase_anon_key)}"
                )
                checkConnection.requestMethod = "GET"

                val checkCode = checkConnection.responseCode
                val checkResponse = checkConnection.inputStream.bufferedReader().use { it.readText() }

                if (checkCode == 200 && checkResponse != "[]") {
                    Log.d("Supabase", "Device token already exists for user, skipping insert")
                    return@Thread
                }

                val url =
                    java.net.URL("https://ffnzaxoasoehbqkzinld.supabase.co/rest/v1/user_devices")
                val connection = url.openConnection() as java.net.HttpURLConnection

                val supabaseKey = getString(R.string.supabase_anon_key)
                connection.setRequestProperty("apikey", supabaseKey)
                connection.setRequestProperty("Authorization", "Bearer $supabaseKey")
                connection.setRequestProperty("Content-Type", "application/json")

                connection.doOutput = true

                val jsonBody = """{
                    "user_id": "$userId",
                    "device_token": "$token",
                    "platform": "android"
                }""".trimIndent()

                connection.outputStream.use { os ->
                    os.write(jsonBody.toByteArray(Charsets.UTF_8))
                }

                val response = try {
                    connection.inputStream.bufferedReader().use { it.readText() }
                } catch (e: java.io.FileNotFoundException) {
                    connection.errorStream.bufferedReader().use { it.readText() }
                }
                Log.d("Supabase", "Response ($checkResponse): $response")

            } catch (e: Exception) {
                Log.e("Supabase", "Failed to save token", e)
            }
        }.start()
    }
}
