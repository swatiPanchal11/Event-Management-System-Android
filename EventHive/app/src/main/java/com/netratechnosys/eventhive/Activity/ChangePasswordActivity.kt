package com.netratechnosys.eventhive.Activity

import android.content.Intent
import android.os.Bundle
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.util.Log
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.netratechnosys.eventhive.Const
import com.netratechnosys.eventhive.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class ChangePasswordActivity : AppCompatActivity() {

    private val TAG = "====change===="

    private lateinit var edtPass: EditText
    private lateinit var edtConPass: EditText
    private lateinit var imgPasswordView: ImageView
    private lateinit var imgConPasswordView: ImageView
    private var isPasswordVisible = false
    private lateinit var btnConfirm: TextView
    private lateinit var llBack: LinearLayout

    private var token: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_change_password)

        Log.d(TAG, "Activity started")

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        edtPass = findViewById(R.id.editPassword)
        edtConPass = findViewById(R.id.editConfirmPassword)
        imgPasswordView = findViewById(R.id.imgPasswordView)
        imgConPasswordView = findViewById(R.id.imgConPasswordView)
        btnConfirm = findViewById(R.id.btnConfirm)
        llBack = findViewById(R.id.llBack)

        viewPass()
        llBack.setOnClickListener { finish() }

        // Parse token from deep link
        val uri = intent.data
        Log.d(TAG, "Deep link URI: $uri")

        val fragment = uri?.fragment
        Log.d(TAG, "Fragment: $fragment")

        token = fragment?.split("&")
            ?.firstOrNull { it.startsWith("access_token=") }
            ?.split("=")
            ?.get(1)

        Log.d(TAG, "Parsed Token: $token")

        if (token.isNullOrEmpty()) {
            Log.e(TAG, "Token is NULL or EMPTY")
            Const(this).ShowDialog("Invalid or expired reset link.")
            finish()
            return
        }

        setupConfirmButton()
    }

    private fun setupConfirmButton() {
        btnConfirm.setOnClickListener {

            val newPassword = edtPass.text.toString().trim()
            val confirmPassword = edtConPass.text.toString().trim()

            Log.d(TAG, "Confirm clicked")

            if (newPassword.isEmpty()) {
                Log.e(TAG, "New password empty")
                Const(this).ShowDialog("Please enter new password.")
                return@setOnClickListener
            }
            if (confirmPassword.isEmpty()) {
                Log.e(TAG, "Confirm password empty")
                Const(this).ShowDialog("Please enter confirm password.")
                return@setOnClickListener
            }
            if (newPassword != confirmPassword) {
                Log.e(TAG, "Passwords do not match")
                Const(this).ShowDialog("Passwords do not match.")
                return@setOnClickListener
            }

            Log.d(TAG, "Password validation passed")

            token?.let { t ->
                lifecycleScope.launch(Dispatchers.IO) {
                    try {
                        val client = OkHttpClient()
                        val json = """{ "password": "$newPassword" }"""

                        Log.d(TAG, "Sending Auth password update request")

                        val request = Request.Builder()
                            .url("https://ffnzaxoasoehbqkzinld.supabase.co/auth/v1/user")
                            .addHeader("Authorization", "Bearer $t")
                            .addHeader("apikey", "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImZmbnpheG9hc29laGJxa3ppbmxkIiwicm9sZSI6InNlcnZpY2Vfcm9sZSIsImlhdCI6MTc2NjExNzQwNSwiZXhwIjoyMDgxNjkzNDA1fQ.fTvddDBGMePXOkAoD4KQk0bu6StUBURNqzN-SKZy6hk")
                            .addHeader("Content-Type", "application/json")
                            .put(json.toRequestBody("application/json".toMediaType()))
                            .build()

                        val response = client.newCall(request).execute()

                        Log.d(TAG, "Auth Response Code: ${response.code}")
                        Log.d(TAG, "Auth Response Message: ${response.message}")

                        if (response.isSuccessful) {

                            Log.d(TAG, "Auth password updated successfully")

                            val userEmail = Const(this@ChangePasswordActivity).getUser()?.email
                            Log.d(TAG, "User email from local: $userEmail")

                            if (userEmail != null) {

                                Log.d(TAG, "Updating users table password")

                                val jsonTable = """{ "password": "$newPassword" }"""
                                val requestTable = Request.Builder()
                                    .url("https://ffnzaxoasoehbqkzinld.supabase.co/rest/v1/users?email=eq.$userEmail")
                                    .addHeader("Authorization", "Bearer $t")
                                    .addHeader("apikey", "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImZmbnpheG9hc29laGJxa3ppbmxkIiwicm9sZSI6InNlcnZpY2Vfcm9sZSIsImlhdCI6MTc2NjExNzQwNSwiZXhwIjoyMDgxNjkzNDA1fQ.fTvddDBGMePXOkAoD4KQk0bu6StUBURNqzN-SKZy6hk")
                                    .addHeader("Content-Type", "application/json")
                                    .patch(jsonTable.toRequestBody("application/json".toMediaType()))
                                    .build()

                                val responseTable = client.newCall(requestTable).execute()

                                Log.d(TAG, "Users Table Response Code: ${responseTable.code}")
                                Log.d(TAG, "Users Table Response Message: ${responseTable.message}")

                                withContext(Dispatchers.Main) {
                                    if (responseTable.isSuccessful) {
                                        Log.d(TAG, "Users table password updated SUCCESS")

                                        Toast.makeText(
                                            this@ChangePasswordActivity,
                                            "Password updated successfully!",
                                            Toast.LENGTH_LONG
                                        ).show()

                                        startActivity(Intent(this@ChangePasswordActivity, LoginActivity::class.java))
                                        finish()
                                    } else {
                                        Log.e(TAG, "Users table update FAILED")

                                        Const(this@ChangePasswordActivity).ShowDialog(
                                            "Failed to update users table: ${responseTable.message}"
                                        )
                                    }
                                }
                            } else {
                                Log.e(TAG, "User email NULL")

                                withContext(Dispatchers.Main) {
                                    Const(this@ChangePasswordActivity).ShowDialog("User email not found!")
                                }
                            }
                        } else {
                            Log.e(TAG, "Auth password update FAILED")

                            withContext(Dispatchers.Main) {
                                Const(this@ChangePasswordActivity).ShowDialog(
                                    "Failed to update Auth password: ${response.message}"
                                )
                            }
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Exception: ${e.message}", e)

                        withContext(Dispatchers.Main) {
                            Const(this@ChangePasswordActivity).ShowDialog("Error: ${e.message}")
                        }
                    }
                }
            }
        }
    }

    private fun passwordVisibility1() {
        Log.d(TAG, "Toggle password visibility 1")

        if (isPasswordVisible) {
            edtPass.transformationMethod = PasswordTransformationMethod.getInstance()
            imgPasswordView.setImageResource(R.drawable.hide)
            isPasswordVisible = false
        } else {
            edtPass.transformationMethod = HideReturnsTransformationMethod.getInstance()
            imgPasswordView.setImageResource(R.drawable.view)
            isPasswordVisible = true
        }
        edtPass.setSelection(edtPass.text?.length ?: 0)
    }

    private fun passwordVisibility2() {
        Log.d(TAG, "Toggle password visibility 2")

        if (isPasswordVisible) {
            edtConPass.transformationMethod = PasswordTransformationMethod.getInstance()
            imgConPasswordView.setImageResource(R.drawable.hide)
            isPasswordVisible = false
        } else {
            edtConPass.transformationMethod = HideReturnsTransformationMethod.getInstance()
            imgConPasswordView.setImageResource(R.drawable.view)
            isPasswordVisible = true
        }
        edtConPass.setSelection(edtConPass.text?.length ?: 0)
    }

    private fun viewPass() {
        imgPasswordView.setOnClickListener { passwordVisibility1() }
        imgConPasswordView.setOnClickListener { passwordVisibility2() }
    }
}
