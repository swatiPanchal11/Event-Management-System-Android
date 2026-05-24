package com.netratechnosys.eventhive.Activity

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.widget.EditText
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.netratechnosys.eventhive.Database.SupabaseHolder
import com.netratechnosys.eventhive.Model.MemoryInsert
import com.netratechnosys.eventhive.R
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class AddMemoryActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "12345"
    }

    private val PICK_IMAGE_REQUEST = 100
    private var selectedImageUri: Uri? = null

    private val REQUEST_CAMERA = 101
    private var cameraImageUri: Uri? = null

    private val CAMERA_PERMISSION_CODE = 102


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(TAG, "onCreate called")

        enableEdgeToEdge()
        setContentView(R.layout.activity_add_memory)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val imgPreview = findViewById<ImageView>(R.id.imgPreview)
        val btnPickImage = findViewById<RelativeLayout>(R.id.btnPickImage)
        val etTitle = findViewById<EditText>(R.id.etTitle)
        val btnSubmit = findViewById<TextView>(R.id.btnSubmit)
        val btnBack = findViewById<ImageView>(R.id.btnBack)

        imgPreview.setOnClickListener {
            Log.d(TAG, "Image Preview button clicked")
            val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
            startActivityForResult(intent, PICK_IMAGE_REQUEST)
        }

        btnBack.setOnClickListener {
            Log.d(TAG, "Back button clicked -> finish()")
            finish()
        }

        btnPickImage.setOnClickListener {
            Log.d(TAG, "Camera button clicked")

            if (checkSelfPermission(android.Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                openCamera()
            } else {
                requestPermissions(arrayOf(android.Manifest.permission.CAMERA), CAMERA_PERMISSION_CODE)
            }
        }

        btnSubmit.setOnClickListener {
            Log.d(TAG, "Submit button clicked")

            if (selectedImageUri == null) {
                Log.w(TAG, "Submit blocked: No image selected")
                Toast.makeText(this, "Please select an image", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val title = etTitle.text.toString()
            Log.d(TAG, "Uploading memory with title: $title, uri: $selectedImageUri")

            uploadMemory(title)
        }
    }

    private fun createImageFile(): java.io.File {
        val storageDir = cacheDir
        return java.io.File.createTempFile(
            "camera_${System.currentTimeMillis()}",
            ".jpg",
            storageDir
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == CAMERA_PERMISSION_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                openCamera()
            } else {
                Toast.makeText(this, "Camera permission denied", Toast.LENGTH_SHORT).show()
            }
        }
    }
    private fun openCamera() {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        startActivityForResult(intent, REQUEST_CAMERA)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (resultCode != Activity.RESULT_OK) {
            Log.w(TAG, "Image selection/capture cancelled")
            return
        }

        when (requestCode) {
            PICK_IMAGE_REQUEST -> {
                selectedImageUri = data?.data
                if (selectedImageUri != null) {
                    findViewById<ImageView>(R.id.imgPreview).setImageURI(selectedImageUri)
                } else {
                    Toast.makeText(this, "Failed to select image", Toast.LENGTH_SHORT).show()
                }
            }
            REQUEST_CAMERA -> {
                val bitmap = data?.extras?.get("data") as? android.graphics.Bitmap
                if (bitmap != null) {
                    findViewById<ImageView>(R.id.imgPreview).setImageBitmap(bitmap)
                    selectedImageUri = saveBitmapToCache(bitmap) // Convert bitmap to Uri for upload
                } else {
                    Toast.makeText(this, "Failed to capture image", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun saveBitmapToCache(bitmap: android.graphics.Bitmap): Uri {
        val file = java.io.File(cacheDir, "camera_${System.currentTimeMillis()}.jpg")
        val fos = java.io.FileOutputStream(file)
        bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 100, fos)
        fos.flush()
        fos.close()
        return Uri.fromFile(file)
    }

    private fun uploadMemory(title: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Log.d(TAG, "uploadMemory() started")

                val filename = "memories/${UUID.randomUUID()}.jpg"
                Log.d(TAG, "Generated filename: $filename")

                val uri = selectedImageUri
                if (uri == null) {
                    Log.e(TAG, "selectedImageUri is null inside uploadMemory()")
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@AddMemoryActivity, "No image selected", Toast.LENGTH_SHORT).show()
                    }
                    return@launch
                }

                Log.d(TAG, "Reading bytes from uri: $uri")
                val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }

                if (bytes == null) {
                    Log.e(TAG, "Failed to read image bytes: bytes=null")
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@AddMemoryActivity, "Failed to read image", Toast.LENGTH_SHORT).show()
                    }
                    return@launch
                }

                Log.i(TAG, "Image bytes read successfully. Size=${bytes.size} bytes")

                // ✅ Upload to bucket
                Log.d(TAG, "Uploading image to Supabase Storage bucket: event_images")
                val bucket = SupabaseHolder.client.storage.from("event_images")

                bucket.upload(
                    path = filename,
                    data = bytes
                ) {
                    upsert = false
                    contentType = ContentType.Image.JPEG
                }

                Log.i(TAG, "Upload success: $filename")

                // ✅ Public url (works if bucket is PUBLIC)
                val publicUrl = bucket.publicUrl(filename)
                Log.i(TAG, "Generated public URL: $publicUrl")

                // ✅ Insert in DB
                val userId = getLoggedInUserId()
                Log.d(TAG, "Fetched userId: $userId")

                if (userId.isNullOrEmpty()) {
                    Log.e(TAG, "User not logged in: userId is null/empty")
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@AddMemoryActivity, "User not logged in", Toast.LENGTH_SHORT).show()
                    }
                    return@launch
                }

                val eventId = intent.getIntExtra("event_id", 0)
                Log.d(TAG, "Fetched eventId from intent: $eventId")

                Log.d(TAG, "Inserting memory into DB table: memories")

                val memoryInsert = MemoryInsert(
                    user_id = userId,
                    title = title,
                    image_url = publicUrl
                )

                SupabaseHolder.client
                    .from("memories")
                    .insert(memoryInsert)


                Log.i(TAG, "Insert response: $memoryInsert")

                withContext(Dispatchers.Main) {
                    if (memoryInsert == null) {
                        Log.i(TAG, "Memory inserted successfully (insertRes == null)")
                        Toast.makeText(this@AddMemoryActivity, "Memory added successfully", Toast.LENGTH_SHORT).show()
                        finish()
                    } else {
                        Log.w(TAG, "Insert returned non-null response: $memoryInsert")
                        Toast.makeText(this@AddMemoryActivity, "Memory Added successfully", Toast.LENGTH_LONG).show()
                        finish()
                    }
                }

            } catch (e: Exception) {
                Log.e(TAG, "Upload failed with exception: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@AddMemoryActivity, "Upload failed: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun getLoggedInUserId(): String? {
        val prefs = getSharedPreferences("MyAppPrefs", MODE_PRIVATE)
        val userId = prefs.getString("current_user_id", null)
        Log.d(TAG, "getLoggedInUserId() -> $userId")
        return userId
    }
}
