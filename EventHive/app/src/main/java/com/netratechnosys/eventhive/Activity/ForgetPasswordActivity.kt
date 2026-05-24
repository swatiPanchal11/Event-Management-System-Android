package com.netratechnosys.eventhive.Activity

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.util.Patterns
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.netratechnosys.eventhive.Const
import com.netratechnosys.eventhive.Database.SupabaseHolder
import com.netratechnosys.eventhive.Model.User
import com.netratechnosys.eventhive.R
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch

class ForgetPasswordActivity : AppCompatActivity() {

    private val TAG = "====change===="

    private lateinit var editEmail: EditText
    private lateinit var btnResetPass: TextView
    private lateinit var llback: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_forget_password)

        Log.d(TAG, "onCreate called")

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        editEmail = findViewById(R.id.editEmail)
        btnResetPass = findViewById(R.id.btnResetPass)
        llback = findViewById(R.id.llBack)

        resetPass()

        llback.setOnClickListener {
            Log.d(TAG, "Back button clicked")
            finish()
        }
    }

    private fun resetPass() {
        btnResetPass.setOnClickListener {

            val email = editEmail.text.toString().trim()
            Log.d(TAG, "Reset button clicked. Entered email: $email")

            when {
                email.isEmpty() -> {
                    Log.w(TAG, "Email field empty")
                    Const(this).ShowDialog("Please enter your email address.")
                }

                !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                    Log.w(TAG, "Invalid email format: $email")
                    Const(this).ShowDialog("Please enter a valid email address.")
                }

                else -> {
                    Log.d(TAG, "Email valid, proceeding to verification")
                    emailVerify()
                }
            }
        }
    }

    private fun emailVerify() {
        val femail = editEmail.text.toString().trim()
        Log.d(TAG, "Starting email verification for: $femail")

        lifecycleScope.launch {
            Const(this@ForgetPasswordActivity).SetProgress(true)

            try {
                Log.d(TAG, "Checking user in database...")

                val userExists = SupabaseHolder.client
                    .from("users")
                    .select {
                        filter { eq("email", femail) }
                    }
                    .decodeSingleOrNull<User>()

                if (userExists != null) {
                    Log.d(TAG, "User found in database: ${userExists.email}")

                    Log.d(TAG, "Sending password recovery email...")
                    val response = SupabaseHolder.client.auth.resetPasswordForEmail(
                        femail,
                        redirectUrl = "eventhive://reset-password"
                    )

                    if (response != null) {
                        Log.d(TAG, "Recovery email sent successfully")

                        val prefs = getSharedPreferences("RESET_PREFS", Context.MODE_PRIVATE)
                        prefs.edit().putString("femail", femail).apply()

                        val intent = Intent(this@ForgetPasswordActivity, CheckEmailActivity::class.java)
                        startActivity(intent)

                        Const(this@ForgetPasswordActivity).SetProgress(false)
                    } else {
                        Log.e(TAG, "Recovery email response was NULL")
                        Const(this@ForgetPasswordActivity).ShowDialog("Failed to send recovery email. Try again.")
                        Const(this@ForgetPasswordActivity).SetProgress(false)
                    }

                } else {
                    Log.w(TAG, "User not found with email: $femail")
                    Const(this@ForgetPasswordActivity).ShowDialog("This email is not registered.")
                    Const(this@ForgetPasswordActivity).SetProgress(false)
                }

            } catch (e: Exception) {
                Log.e(TAG, "Exception occurred: ${e.message}", e)
                Const(this@ForgetPasswordActivity).SetProgress(false)
            }
        }
    }
}
