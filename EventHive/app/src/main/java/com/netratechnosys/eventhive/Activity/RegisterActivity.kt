package com.netratechnosys.eventhive.Activity

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.util.Log
import android.util.Patterns
import android.widget.EditText
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.netratechnosys.eventhive.Const
import com.netratechnosys.eventhive.Database.SupabaseHolder
import com.netratechnosys.eventhive.Model.CreateUser
import com.netratechnosys.eventhive.Model.User
import com.netratechnosys.eventhive.R
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.regex.Pattern

class RegisterActivity : AppCompatActivity() {
    private lateinit var btnBcak: ImageView
    private lateinit var edtFirstName: EditText
    private lateinit var edtLastName: EditText
    private lateinit var edtEmail: EditText
    private lateinit var edtPass: EditText
    private lateinit var edtConPass: EditText
    private lateinit var txtDOB: TextView
    private lateinit var btnRegister: TextView
    private lateinit var txtLogin: TextView
    private lateinit var imgPasswordView: ImageView
    private lateinit var imgConPasswordView: ImageView
    private var isPasswordVisible = false
    private lateinit var picker: RelativeLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_register)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        btnBcak = findViewById(R.id.btnBack)
        edtFirstName = findViewById(R.id.editFirstName)
        edtLastName = findViewById(R.id.editLAstName)
        edtEmail = findViewById(R.id.editEmail)
        edtPass = findViewById(R.id.editPassword)
        edtConPass = findViewById(R.id.editConfirmPassword)
        txtDOB = findViewById(R.id.editBirthDate)
        btnRegister = findViewById(R.id.btnRegister)
        txtLogin = findViewById(R.id.txtLogIn)
        imgPasswordView = findViewById(R.id.imgPasswordView)
        imgConPasswordView = findViewById(R.id.imgConPasswordView)
        picker = findViewById(R.id.picker)

        register()
        viewPass()
        dobPick()
        backtoLogin()
    }

    private fun backtoLogin() {
        txtLogin.setOnClickListener {
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            finish()
        }
        btnBcak.setOnClickListener {
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            finish()
        }
    }

    private fun dobPick() {
        picker.setOnClickListener {
            showDatePicker()
        }
    }

    private fun showDatePicker() {
        val c = Calendar.getInstance()
        val year = c.get(Calendar.YEAR)
        val month = c.get(Calendar.MONTH)
        val day = c.get(Calendar.DAY_OF_MONTH)

        DatePickerDialog(this, { _, selectedYear, selectedMonth, selectedDay ->
            // Format for display (optional)
            val display = "$selectedDay-${selectedMonth + 1}-$selectedYear"
            txtDOB.text = display

            // Format for Supabase/Postgres
            val formattedForDb = String.format("%04d-%02d-%02d", selectedYear, selectedMonth + 1, selectedDay)
            txtDOB.tag = formattedForDb  // store formatted date in tag or variable for database use
        }, year, month, day).show()
    }


    private fun passwordVisibility1() {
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
        imgPasswordView.setOnClickListener {
            passwordVisibility1()
        }
        imgConPasswordView.setOnClickListener {
            passwordVisibility2()
        }
    }

    private fun register() {
        btnRegister.setOnClickListener {
            val firstName = edtFirstName.text.toString().trim()
            val lastName = edtLastName.text.toString().trim()
            val email = edtEmail.text.toString().trim()
            val password = edtPass.text.toString().trim()
            val confirmPassword = edtConPass.text.toString().trim()
            val dob = txtDOB.tag?.toString()?.trim() ?:""

            val patternPass = Pattern.compile(
                """^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[!@#\$%^&*()_+\-=\[\]{};':"\\|,.<>/?]).{8,}$"""
            )
            when {
                firstName.isEmpty() -> {
                    Const(this).ShowDialog("Please enter your first name.")
                }

                lastName.isEmpty() -> {
                    Const(this).ShowDialog("Please enter your last name.")
                }

                email.isEmpty() -> {
                    Const(this).ShowDialog("Please enter your email address.")
                }

                !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                    Const(this).ShowDialog("Please enter a valid email address.")
                }

                password.isEmpty() -> {
                    Const(this).ShowDialog("Please enter your password.")
                }

                !patternPass.matcher(password).matches() -> {
                    Const(this).ShowDialog("Password must contain at least one uppercase letter, one lowercase letter, one digit, and one special character.")
                }

                confirmPassword.isEmpty() -> {
                    Const(this).ShowDialog("Please enter confirm password.")
                }

                confirmPassword != password -> {
                    Const(this).ShowDialog("Confirm password must match the password.")
                }

                dob.isEmpty() -> {
                    Const(this).ShowDialog("Please select your date of birth.")
                }

                else -> {
                    registerUser(firstName, lastName, email, password, dob)
                }
            }
        }
    }

//    private fun registerUser(
//        firstName: String,
//        lastName: String,
//        email: String,
//        password: String,
//        dob: String,
//    ) {
//        lifecycleScope.launch {
//            Const(this@RegisterActivity).SetProgress(true)
//
//            try {
//                val user = User(
//                    fname = firstName,
//                    lname = lastName,
//                    email = email,
//                    password = password,
//                    dob = dob
//                )
//
//                val registerUser = SupabaseHolder.client
//                    .from("users")
//                    .insert(user){
//                        select()
//                    }
//                    .decodeSingle<User>()
//
//                Const(this@RegisterActivity).SetProgress(false)
//                // Save user in SharedPreferences
////                Const(this@RegisterActivity).setUser2(user)
////                // Also set as current user session
//                Const(this@RegisterActivity).setCurrentUser(registerUser,"email")
//
////                Const(this@RegisterActivity).setCurrentUser(user)
//
//
//                Toast.makeText(this@RegisterActivity, "Registered successful!", Toast.LENGTH_LONG).show()
//                startActivity(Intent(this@RegisterActivity, DashboardActivity::class.java))
//                finish()
//
//            } catch (e: Exception) {
//                Const(this@RegisterActivity).SetProgress(false)
//                Log.e("====user====", "Error registering user", e)
//            }
//        }
//    }

    private fun registerUser(
        firstName: String,
        lastName: String,
        email: String,
        password: String,
        dob: String
    ) {
        lifecycleScope.launch {
            Const(this@RegisterActivity).SetProgress(true)

            try {
                // 1️⃣ SIGN UP (no user/session returned in latest SDK)
                SupabaseHolder.client.auth.signUpWith(Email) {
                    this.email = email
                    this.password = password
                }

                // 2️⃣ GET CURRENT USER (THIS IS THE FIX)
                val authUser = SupabaseHolder.client.auth.currentUserOrNull()
                    ?: throw Exception("User not logged in after signup")

                val authUserId = authUser.id

                // 3️⃣ CREATE USER PROFILE
                val userProfile = User(
                    id = authUserId,
                    fname = firstName,
                    lname = lastName,
                    email = email,
                    dob = dob
                )

                // 4️⃣ INSERT INTO DATABASE
                SupabaseHolder.client
                    .from("users")
                    .insert(userProfile)

                // 5️⃣ SAVE LOCALLY
                Const(this@RegisterActivity).setCurrentUser(userProfile)

                Toast.makeText(
                    this@RegisterActivity,
                    "Registered successfully!",
                    Toast.LENGTH_LONG
                ).show()

                startActivity(Intent(this@RegisterActivity, DashboardActivity::class.java))
                finish()

            } catch (e: Exception) {
                Log.e("====Register====", "Error"+ e.message)

                Const(this@RegisterActivity).ShowDialog(
                    e.message ?: "Registration failed"
                )
            } finally {
                Const(this@RegisterActivity).SetProgress(false)
            }
        }
    }

}

