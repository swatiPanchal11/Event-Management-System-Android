package com.netratechnosys.eventhive.Activity

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.util.Log
import android.util.Patterns
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.netratechnosys.eventhive.Const
import com.netratechnosys.eventhive.Database.SupabaseHolder
import com.netratechnosys.eventhive.Model.User
import com.netratechnosys.eventhive.R
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch
import java.util.regex.Pattern

class LoginActivity : AppCompatActivity() {

    private lateinit var editEmail: EditText
    private lateinit var editPassword: EditText
    private lateinit var txtForgetPass: TextView
    private lateinit var btnLogin: TextView
    private lateinit var google: LinearLayout
    private lateinit var txtSignUp: TextView
    private lateinit var imgPasswordView: ImageView
    private var isPasswordVisible = false
    private val RC_SIGN_IN = 1001
    var lastClickTime: kotlin.Long = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_login)

        // **Add this right after setContentView**
        val prefs = getSharedPreferences("MyAppPrefs", MODE_PRIVATE)
        val savedUserId = prefs.getString("current_user_id", null)
        if (!savedUserId.isNullOrEmpty()) {
            // User is already logged in, navigate directly
            startActivity(Intent(this, DashboardActivity::class.java))
            finish()
        }

        // ... your existing code
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        editEmail = findViewById(R.id.editEmail)
        editPassword = findViewById(R.id.editPassword)
        txtForgetPass = findViewById(R.id.txtForgotPass)
        btnLogin = findViewById(R.id.btnLogin)
        google = findViewById(R.id.google)
        txtSignUp = findViewById(R.id.txtSignUp)
        imgPasswordView = findViewById(R.id.imgPasswordView)

        login()
        googleLogin()
        signUp()
        viewPass()
        forgetPass()
    }

    /* ---------------- GOOGLE LOGIN ---------------- */

    private fun googleLogin() {
        google.setOnClickListener {
            if (SystemClock.elapsedRealtime() - lastClickTime < 1000) {
                return@setOnClickListener; // Ignore rapid clicks
            }
            lastClickTime = SystemClock.elapsedRealtime()

            // Configure Google Sign-In
            val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.web_client_id)) // Your web client ID
                .requestEmail()
                .build()

            val googleSignInClient = GoogleSignIn.getClient(this, gso)
            val signInIntent = googleSignInClient.signInIntent
            startActivityForResult(signInIntent, RC_SIGN_IN)
        }
    }

    // 3. Handle Sign-In Result
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == RC_SIGN_IN) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(data)
            try {
                val account = task.getResult(ApiException::class.java)
                val idToken = account.idToken
                if (idToken != null) {
                    // Sign in to Supabase with Google ID token
                    lifecycleScope.launch {
                        Const(this@LoginActivity).SetProgress(true)

                        val result = signInWithSupabase(idToken)
                        when (result) {
                            is AuthResponse.Success -> {
                                Const(this@LoginActivity).SetProgress(false)

                                val session = SupabaseHolder.client.auth.currentSessionOrNull()

                                // 1️⃣ Save minimal session in SharedPreferences (keeps your current working logic)
                                val prefs = getSharedPreferences("MyAppPrefs", MODE_PRIVATE)
                                prefs.edit().apply {
                                    putString("current_user_id", session?.user?.id)
                                    putString("user_email", account.email)
                                    putString("login_type", "google")
                                    putString("access_token", session?.accessToken)
                                    putString("refresh_token", session?.refreshToken)
                                    apply()
                                }

                                // 2️⃣ Also save a User object via Const (persistent session)
                                val user = User(
                                    id = session?.user?.id ?: "",
                                    email = account.email ?: ""
                                    // Only fill mandatory fields to avoid errors
                                )
                                Const(this@LoginActivity).setCurrentUser(user, "google")

                                // 3️⃣ Navigate to dashboard
                                Toast.makeText(this@LoginActivity, "Google Login Success", Toast.LENGTH_SHORT).show()
                                startActivity(Intent(this@LoginActivity, DashboardActivity::class.java))
                                finish()
                            }

                            is AuthResponse.Error -> {
                                Const(this@LoginActivity).SetProgress(false)
                                Log.e("GoogleLogin", result.message ?: "Google Login failed", result.exception)
                                Toast.makeText(this@LoginActivity, result.message, Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                } else {
                    Const(this@LoginActivity).SetProgress(false)
                    Toast.makeText(this, "ID Token is null", Toast.LENGTH_SHORT).show()
                }
            } catch (e: ApiException) {
                Const(this@LoginActivity).SetProgress(false)
                Log.e("GoogleLogin", "Google sign-in failed", e)
                Toast.makeText(this, "Google sign-in failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // 4. Supabase Sign-In
    sealed interface AuthResponse {
        object Success : AuthResponse
        data class Error(val message: String?, val exception: Exception?) : AuthResponse
    }

    private suspend fun signInWithSupabase(idToken: String): AuthResponse {
        return try {
            SupabaseHolder.client.auth.signInWith(IDToken) {
                this.idToken = idToken
                provider = Google
            }
            AuthResponse.Success
        } catch (e: Exception) {
            AuthResponse.Error(e.message, e)
        }
    }
    /* ---------------- NORMAL LOGIN ---------------- */

    private fun login() {
        btnLogin.setOnClickListener {
            val email = editEmail.text.toString().trim()
            val password = editPassword.text.toString().trim()

            val patternPass = Pattern.compile(
                """^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[!@#\$%^&*()_+\-=\[\]{};':"\\|,.<>/?]).{8,}$"""
            )

            when {
                email.isEmpty() -> Const(this).ShowDialog("Please enter your email address.")
                !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> Const(this).ShowDialog("Please enter a valid email address.")
                password.isEmpty() -> Const(this).ShowDialog("Please enter your password.")
                !patternPass.matcher(password).matches() ->
                    Const(this).ShowDialog("Password must contain at least one uppercase letter, one lowercase letter, one digit, and one special character.")

                else -> loginUser(email, password)
            }
        }
    }

//    private fun loginUser(email: String, password: String) {
//        lifecycleScope.launch {
//
//            Const(this@LoginActivity).SetProgress(true)
//
//            try {
//                val user = SupabaseHolder.client
//                    .from("users")
//                    .select {
//                        filter {
//                            eq("email", email)
//                            eq("password", password)
//                        }
//                    }
//                    .decodeSingleOrNull<User>() // id will now be included
//
//
//                if (user != null) {
//                    Const(this@LoginActivity).SetProgress(false)
//
//                    // Save the full User object in persistent session
////                    Const(this@LoginActivity).setCurrentUser(user, "email")
//                    Const(this@LoginActivity).setCurrentUser(user)
//
//                    Toast.makeText(this@LoginActivity, "Login successful!", Toast.LENGTH_LONG).show()
//
//                    val intent = Intent(this@LoginActivity, DashboardActivity::class.java)
//                    startActivity(intent)
//                    finish()
//
//
//            } else {
//                    Log.e("========", "Error logging in", user)
//                    Const(this@LoginActivity).ShowDialog("Login failed. Please check your credentials and try again.")
//                    Const(this@LoginActivity).SetProgress(false)
//                }
//            } catch (e: Exception) {
//                Const(this@LoginActivity).SetProgress(false)
//                Log.e("========", "Error logging in" + e.message)
//            }
//        }
//    }

//    private fun loginUser(email: String, password: String) {
//        lifecycleScope.launch {
//            Const(this@LoginActivity).SetProgress(true)
//            try {
//                // 1️⃣ Try Supabase Auth login
//                try {
//                    SupabaseHolder.client.auth.signInWith(Email) {
//                        this.email = email
//                        this.password = password
//                    }
//
//                    val session = SupabaseHolder.client.auth.currentSessionOrNull()
//                    val authUser = session?.user
//                        ?: throw Exception("Login failed: user not found")
//
//                    // Fetch user profile from 'users' table
//                    val userProfile = SupabaseHolder.client
//                        .from("users")
//                        .select {
//                            filter { eq("id", authUser.id) }
//                        }
//                        .decodeSingleOrNull<User>()
//
//                    if (userProfile != null) {
//                        Const(this@LoginActivity).setCurrentUser(userProfile, "email")
//                        Toast.makeText(this@LoginActivity, "Login successful!", Toast.LENGTH_LONG).show()
//                        startActivity(Intent(this@LoginActivity, DashboardActivity::class.java))
//                        finish()
//                        return@launch
//                    } else {
//                        throw Exception("Profile not found for Auth user")
//                    }
//                } catch (e: io.github.jan.supabase.auth.exception.AuthRestException) {
//                    Log.e("LoginError", "Auth login failed: ${e.message}")
//                    // Continue to fallback
//                }
//
//                // 2️⃣ Fallback to old users table (non-auth users)
//                val oldUser = SupabaseHolder.client
//                    .from("users")
//                    .select {
//                        filter {
//                            eq("email", email)
//                            eq("password", password)  // old users still have passwords stored
//                        }
//                    }
//                    .decodeSingleOrNull<User>()
//
//                if (oldUser != null) {
//                    // Use fallback session type "legacy"
//                    Const(this@LoginActivity).setCurrentUser(oldUser, "legacy")
//                    Toast.makeText(this@LoginActivity, "Login successful (legacy)!", Toast.LENGTH_LONG).show()
//                    startActivity(Intent(this@LoginActivity, DashboardActivity::class.java))
//                    finish()
//                } else {
//                    throw Exception("Login failed: invalid credentials")
//                }
//
//            } catch (e: Exception) {
//                Log.e("LoginError", "Error logging in ==== " + e.message)
//                Const(this@LoginActivity).ShowDialog(e.message ?: "Login failed")
//            } finally {
//                Const(this@LoginActivity).SetProgress(false)
//            }
//        }
//    }

    private fun loginUser(email: String, password: String) {
        lifecycleScope.launch {
            Const(this@LoginActivity).SetProgress(true)
            try {
                // 1️⃣ Try Supabase Auth login first
                var authUser = try {
                    SupabaseHolder.client.auth.signInWith(Email) {
                        this.email = email
                        this.password = password
                    }
                    SupabaseHolder.client.auth.currentSessionOrNull()?.user
                } catch (e: Exception) {
                    null
                }

                if (authUser != null) {
                    // ✅ Auth login successful
                    handleUserProfile(authUser.id, "auth")
                    return@launch
                }

                // 2️⃣ Fallback: Legacy user table login
                val legacyUser = SupabaseHolder.client
                    .from("users")
                    .select {
                        filter {
                            eq("email", email)
                            eq("password", password) // TODO: hash if you plan to secure legacy passwords
                        }
                    }
                    .decodeSingleOrNull<User>()

                if (legacyUser != null) {
                    // Optional: migrate legacy user to Supabase Auth
                    val migratedAuthUser = try {
                        SupabaseHolder.client.auth.signUpWith(Email) {
                            this.email = email
                            this.password = password
                        }
                    } catch (e: Exception) {
                        null // If already exists, ignore
                    }

                    handleUserProfile(legacyUser.id ?: migratedAuthUser?.id, "legacy", legacyUser)
                } else {
                    // ❌ Neither auth nor legacy worked
                    Const(this@LoginActivity).ShowDialog("Invalid email or password")
                }

            } catch (e: Exception) {
                Log.e("LoginError", "Error logging in ==== ${e.message}")
                Const(this@LoginActivity).ShowDialog(e.message ?: "Login failed")
            } finally {
                Const(this@LoginActivity).SetProgress(false)
            }
        }
    }

    /**
     * Fetch user profile and save locally
     * @param userId Supabase Auth ID or legacy user id
     * @param loginType "auth" or "legacy"
     * @param legacyUser optional, if loginType is legacy
     */
    private suspend fun handleUserProfile(userId: String?, loginType: String, legacyUser: User? = null) {
        if (userId == null) {
            Const(this@LoginActivity).ShowDialog("User ID is missing")
            return
        }

        val userProfile = if (loginType == "auth") {
            // Fetch profile by auth user id
            SupabaseHolder.client
                .from("users")
                .select {
                    filter { eq("id", userId) }
                }
                .decodeSingleOrNull<User>()
        } else {
            // Legacy user: use local record
            legacyUser
        }

        if (userProfile != null) {
            // Save current user
            Const(this@LoginActivity).setCurrentUser(userProfile, loginType)

            // Optional: save in SharedPreferences
            val prefs = getSharedPreferences("MyAppPrefs", MODE_PRIVATE)
            prefs.edit().apply {
                putString("current_user_id", userProfile.id)
                putString("user_email", userProfile.email)
                putString("login_type", loginType)
                apply()
            }

            Toast.makeText(this@LoginActivity, "Login successful!", Toast.LENGTH_LONG).show()
            startActivity(Intent(this@LoginActivity, DashboardActivity::class.java))
            finish()
        } else {
            Const(this@LoginActivity).ShowDialog("User profile not found")
        }
    }

    /* ---------------- UI HELPERS ---------------- */

    private fun signUp() {
        txtSignUp.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
            finish()
        }
    }

    private fun forgetPass() {
        txtForgetPass.setOnClickListener {
            startActivity(Intent(this, ForgetPasswordActivity::class.java))
        }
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

}
