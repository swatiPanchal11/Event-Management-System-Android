package com.netratechnosys.adminhive.Activity

import android.content.Intent
import android.os.Bundle
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.util.Log
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.netratechnosys.adminhive.Const
import com.netratechnosys.adminhive.Model.User
import com.netratechnosys.adminhive.R
import com.netratechnosys.eventhive.Database.SupabaseHolder
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {
    private lateinit var editEmail: EditText
    private lateinit var editPassword: EditText
    private lateinit var btnLogin: TextView
    private lateinit var imgPasswordView: ImageView
    private var isPasswordVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_login)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        editEmail = findViewById(R.id.editEmail)
        editPassword = findViewById(R.id.editPassword)
        btnLogin = findViewById(R.id.btnLogin)
        imgPasswordView = findViewById(R.id.imgPasswordView)

        viewPass()
        login()

    }

    private fun viewPass() {
        imgPasswordView.setOnClickListener { passwordVisibility() }
    }

    private fun passwordVisibility() {
        if (isPasswordVisible) {
            editPassword.transformationMethod = PasswordTransformationMethod.getInstance()
            imgPasswordView.setImageResource(R.drawable.hide)
        } else {
            editPassword.transformationMethod = HideReturnsTransformationMethod.getInstance()
            imgPasswordView.setImageResource(R.drawable.view)
        }
        isPasswordVisible = !isPasswordVisible
        editPassword.setSelection(editPassword.text?.length ?: 0)
    }

    private fun login() {
        // Check if user is already logged in
        val prefs = getSharedPreferences("MyAppPrefs", MODE_PRIVATE)
        val isAdmin = prefs.getBoolean("is_admin", false)
        val savedEmail = prefs.getString("user_email", null)

        if (isAdmin && !savedEmail.isNullOrEmpty()) {
            // User already logged in, go to Dashboard
            startActivity(Intent(this, DashboardActivity::class.java))
            finish()
            return
        }

        // Set up click listener for login button
        btnLogin.setOnClickListener {
            val email = editEmail.text.toString().trim()
            val password = editPassword.text.toString().trim()

            // Password pattern: at least 1 upper, 1 lower, 1 digit, 1 special char, min 8 chars
            val patternPass = Regex("""^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[!@#\$%^&*()_+\-=\[\]{};':"\\|,.<>/?]).{8,}$""")

            when {
                email.isEmpty() -> Const(this).ShowDialog("Please enter your email address.")
                !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches() -> Const(this).ShowDialog("Please enter a valid email address.")
                password.isEmpty() -> Const(this).ShowDialog("Please enter your password.")
                !patternPass.matches(password) -> Const(this).ShowDialog(
                    "Password must contain at least one uppercase letter, one lowercase letter, one digit, and one special character."
                )

                else -> loginUser(email, password) // call your login function
            }
        }
    }


    private fun loginUser(email: String, password: String) {
        lifecycleScope.launch {
            Const(this@LoginActivity).SetProgress(true)

            try {
                val user = SupabaseHolder.client
                    .from("users")
                    .select {
                        filter {
                            eq("email", email)
                            eq("password", password)
                            eq("is_admin", true) // Only admin can login
                        }
                    }
                    .decodeSingleOrNull<User>()

                if (user != null) {
                    // Persist login
                    Const(this@LoginActivity).SetProgress(false)
// Persist login in SharedPreferences
                    val prefs = getSharedPreferences("MyAppPrefs", MODE_PRIVATE)
                    prefs.edit().apply {
                        user.is_admin?.let { putBoolean("is_admin", it) }  // save admin flag
                        putString("user_email", user.email)   // save email
                        apply()
                    }
                    Toast.makeText(this@LoginActivity, "Login successful!", Toast.LENGTH_LONG).show()
                    startActivity(Intent(this@LoginActivity, DashboardActivity::class.java))
                    finish()
                } else {
                    Const(this@LoginActivity).SetProgress(false)
                    Const(this@LoginActivity).ShowDialog("Login failed. Either wrong credentials or you are not an admin.")
                }
            } catch (e: Exception) {
                Const(this@LoginActivity).SetProgress(false)
                Log.e("LoginError", "Error logging in: ${e.message}")
            }
        }
    }

}