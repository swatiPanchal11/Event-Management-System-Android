package com.netratechnosys.eventhive.Activity

import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.netratechnosys.eventhive.Database.SupabaseHolder
import com.netratechnosys.eventhive.Model.UserProfile
import com.netratechnosys.eventhive.R
import com.netratechnosys.eventhive.databinding.ActivityEditProfileBinding
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.launch
import java.util.Calendar

class EditProfileActivity : AppCompatActivity() {
    private lateinit var binding: ActivityEditProfileBinding
    private val PICK_IMAGE_REQUEST = 1001
    private var user: UserProfile? = null
    private var selectedImageUri: Uri? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding=ActivityEditProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        binding.btnBack.setOnClickListener { finish() }

        user = intent.getParcelableExtra<UserProfile>("user")
        // Receive the user
        user?.let {
            binding.editFirstName.setText(it.fname)
            binding.editLAstName.setText(it.lname)
            binding.editEmail.setText(it.email)
            binding.editBirthDate.text = it.dob ?: ""

            // Load profile image
            it.profile_url?.let { url ->
                Glide.with(this)
                    .load(url)
                    .placeholder(R.drawable.ic_user)
                    .error(R.drawable.ic_user)
                    .into(binding.profileImage)
            }
        }

        binding.picker.setOnClickListener {
            showDatePicker()
        }

        binding.btnEditImage.setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK)
            intent.type = "image/*"
            startActivityForResult(intent, PICK_IMAGE_REQUEST)
        }

        binding.btnUpdate.setOnClickListener {
            lifecycleScope.launch {
                // 1. If a new image was picked, upload it first
                val imageUrl = selectedImageUri?.let { uri ->
                    uploadImageToSupabase(uri)
                } ?: user?.profile_url  // fallback to existing URL if no new image

                // 2. Then update profile fields with new image URL
                updateUserProfile(imageUrl)
            }
        }

    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (resultCode == RESULT_OK && requestCode == PICK_IMAGE_REQUEST) {
            selectedImageUri = data?.data
            selectedImageUri?.let { uri ->
                // Show in ImageView immediately
                binding.profileImage.setImageURI(uri)
            }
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
            binding.editBirthDate.text = display

            // Format for Supabase/Postgres
            val formattedForDb = String.format("%04d-%02d-%02d", selectedYear, selectedMonth + 1, selectedDay)
            binding.editBirthDate.tag = formattedForDb  // store formatted date in tag or variable for database use
        }, year, month, day).show()
    }


    private suspend fun uploadImageToSupabase(imageUri: Uri): String? {
        val bytes = contentResolver.openInputStream(imageUri)?.readBytes()
            ?: return null

        val filename = "profile_${System.currentTimeMillis()}.jpg"

        return try {
            SupabaseHolder.client.storage
                .from("event_images")
                .upload(path = filename, data = bytes) { upsert = true }

            SupabaseHolder.client
                .storage
                .from("event_images")
                .publicUrl(filename)

        } catch (e: Exception) {
            Log.e("EditProfile", "Upload failed", e)
            null
        }
    }

    private suspend fun updateUserProfile(imageUrl: String?) {
        val u = user ?: return

        val fname = binding.editFirstName.text.toString().trim()
        val lname = binding.editLAstName.text.toString().trim()
        val email = binding.editEmail.text.toString().trim()
        val dob = binding.editBirthDate.tag?.toString() ?: binding.editBirthDate.text.toString().trim()

        if (u.id.isNullOrEmpty()) return

        try {
            val response = SupabaseHolder.client
                .from("users")
                .update(
                    mapOf(
                        "fname" to fname,
                        "lname" to lname,
                        "email" to email,
                        "dob" to dob,
                        "profile_url" to imageUrl
                    )
                ) {
                    filter { eq("id", u.id) }
                }

            if (response.data != null) {
                Toast.makeText(this@EditProfileActivity, "Profile updated!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this@EditProfileActivity, "Update failed", Toast.LENGTH_SHORT).show()
            }

        } catch (e: Exception) {
            Log.e("EditProfile", "Exception updating profile", e)
            Toast.makeText(this@EditProfileActivity, "Update error: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateUserProfile() {
        val u = user ?: return

        val fname = binding.editFirstName.text.toString().trim()
        val lname = binding.editLAstName.text.toString().trim()
        val email = binding.editEmail.text.toString().trim()
        val dob = binding.editBirthDate.tag?.toString() ?: binding.editBirthDate.text.toString().trim()

        if (u.id.isNullOrEmpty()) {
            Toast.makeText(this, "User ID is missing", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            try {
                val response = SupabaseHolder.client
                    .from("users")
                    .update(mapOf(
                        "fname" to fname,
                        "lname" to lname,
                        "email" to email,
                        "dob" to dob
                    )) {
                        filter {
                            eq("id", u.id)
                        }
                    }

                if (response.data != null) {
                    Toast.makeText(this@EditProfileActivity, "Profile updated!", Toast.LENGTH_SHORT).show()
                    Log.d("UpdateProfile", "Profile updated successfully: ${response.data}")
                } else {
                    Toast.makeText(this@EditProfileActivity, "Update failed", Toast.LENGTH_SHORT).show()
                    Log.e("UpdateProfile", "Update failed: ${response.data}")
                }

            } catch (e: Exception) {
                Log.e("UpdateProfile", "Exception updating profile", e)
                Toast.makeText(this@EditProfileActivity, "Update error: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }


}