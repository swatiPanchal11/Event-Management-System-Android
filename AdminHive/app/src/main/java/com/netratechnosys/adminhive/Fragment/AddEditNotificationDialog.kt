package com.netratechnosys.adminhive.Fragment

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.netratechnosys.adminhive.Adapter.SelectedImagesAdapter
import com.netratechnosys.adminhive.Const
import com.netratechnosys.adminhive.R
import com.netratechnosys.eventhive.Database.SupabaseHolder
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.UUID

class AddNotificationDialog : DialogFragment() {

    private val selectedImages = mutableListOf<Uri>()
    private lateinit var adapter: SelectedImagesAdapter

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = Dialog(requireContext())
        dialog.setContentView(R.layout.dialog_add_edit_notification)
        dialog.setCancelable(true)

        dialog.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val btnBack = dialog.findViewById<ImageView>(R.id.btnBack)
        val btnSend = dialog.findViewById<TextView>(R.id.btnPush)
        val etTitle = dialog.findViewById<EditText>(R.id.editNotificationTitle)
        val etMessage = dialog.findViewById<EditText>(R.id.editMessage)
        val rvUploadImg = dialog.findViewById<TextView>(R.id.rvUploadImg)
        val rvSelectedImages = dialog.findViewById<RecyclerView>(R.id.rvSelectedImages)

        // ---- Image RecyclerView ----
        adapter = SelectedImagesAdapter(selectedImages) { uri ->
            selectedImages.remove(uri)
            adapter.notifyDataSetChanged()
        }
        rvSelectedImages.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        rvSelectedImages.adapter = adapter

        // Always "Send" (Add only)
        btnSend.text = "Send"

        // Back button
        btnBack.setOnClickListener { dismiss() }

        // Upload image click
        rvUploadImg.setOnClickListener { openGalleryForSingleImage() }

        // ---- Send click ----
        btnSend.setOnClickListener {
            val titleText = etTitle.text.toString().trim()
            val messageText = etMessage.text.toString().trim()

            if (titleText.isEmpty() || messageText.isEmpty()) {
                Toast.makeText(requireContext(), "Please enter title and message", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            lifecycleScope.launch(Dispatchers.IO) {
                try {
                    // Show progress
                    withContext(Dispatchers.Main) {
                        Const(requireContext()).SetProgress(true)
                    }

                    // Upload image if selected
                    val imageUrl: String? = when {
                        selectedImages.isEmpty() -> null
                        selectedImages[0].toString().startsWith("http") -> selectedImages[0].toString()
                        else -> uploadImageToSupabase(requireContext(), selectedImages[0])
                    }

                    // 1️⃣ FCM payload
                    val fcmJson = JSONObject().apply {
                        put("title", titleText)
                        put("message", messageText)
                        put("secret", "abc123")
                        put("image_url", imageUrl)
                    }

                    val apikey = getString(R.string.supabase_anon_key)


                    val fcmRequestBody = fcmJson.toString()
                        .toRequestBody("application/json; charset=utf-8".toMediaType())

                    val fcmRequest = Request.Builder()
                        .url("https://ffnzaxoasoehbqkzinld.supabase.co/functions/v1/sendNotification")
                        .post(fcmRequestBody)
                        .addHeader("Content-Type", "application/json")
                        .addHeader("Accept", "application/json")
                        .addHeader("Authorization", "Bearer ${apikey}")
                        .addHeader("apikey", apikey)
                        .build()

                    val client = OkHttpClient()
                    val fcmResponse = client.newCall(fcmRequest).execute()
                    val fcmResponseBody = fcmResponse.body?.string() ?: "No response"

                    Log.d("FCM", "Request body: $fcmJson")
                    Log.d("FCM", "Response code: ${fcmResponse.code}")
                    Log.d("FCM", "Response body: $fcmResponseBody")

                    // 2️⃣ Supabase payload (always POST)
                    val supabaseJson = JSONObject().apply {
                        put("title", titleText)
                        put("message", messageText)
                        if (imageUrl != null) put("image_url", imageUrl)
                    }

                    val supabaseRequestBody = supabaseJson.toString()
                        .toRequestBody("application/json; charset=utf-8".toMediaType())

                    val supabaseUrl = "https://ffnzaxoasoehbqkzinld.supabase.co/rest/v1/notifications"

                    val supabaseRequest = Request.Builder()
                        .url(supabaseUrl)
                        .post(supabaseRequestBody)
                        .addHeader("apikey", apikey)
                        .addHeader("Authorization", "Bearer $apikey")
                        .addHeader("Content-Type", "application/json")
                        .addHeader("Prefer", "return=representation")
                        .build()

                    val supabaseResponse = client.newCall(supabaseRequest).execute()
                    val supabaseResponseBody = supabaseResponse.body?.string() ?: "No response"
                    Log.d("SUPABASE", "Insert response: $supabaseResponseBody")

                    // Update UI
                    withContext(Dispatchers.Main) {
                        Const(requireContext()).SetProgress(false)

                        if (fcmResponse.isSuccessful) {
                            Toast.makeText(requireContext(), "Notification sent!", Toast.LENGTH_LONG).show()
                            etTitle.text.clear()
                            etMessage.text.clear()
                            selectedImages.clear()
                            adapter.notifyDataSetChanged()
                            dismiss()
                        } else {
                            Toast.makeText(requireContext(), "Error sending: $fcmResponseBody", Toast.LENGTH_LONG).show()
                        }
                    }

                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        Const(requireContext()).SetProgress(false)
                        Toast.makeText(requireContext(), "Exception: ${e.message}", Toast.LENGTH_LONG).show()
                        Log.e("NOTIFICATION_ERROR", e.stackTraceToString())
                    }
                }
            }
        }

        return dialog
    }

    // ----- Helper functions -----
    private fun openGalleryForSingleImage() {
        val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "image/*"
        }
        startActivityForResult(Intent.createChooser(intent, "Select Image"), 101)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 101 && resultCode == Activity.RESULT_OK) {
            data?.data?.let { uri ->
                selectedImages.clear()
                selectedImages.add(uri)
                adapter.notifyDataSetChanged()
            }
        }
    }

    private suspend fun uploadImageToSupabase(context: Context, uri: Uri): String? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val bytes = inputStream.readBytes()
            val fileName = "${UUID.randomUUID()}.jpg"
            SupabaseHolder.client.storage.from("event_images").upload(fileName, bytes)
            "https://ffnzaxoasoehbqkzinld.supabase.co/storage/v1/object/public/event_images/$fileName"
        } catch (e: Exception) {
            Log.e("SupabaseUpload", "Error: ${e.message}")
            null
        }
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.apply {
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(0.6f)
        }
    }
}
