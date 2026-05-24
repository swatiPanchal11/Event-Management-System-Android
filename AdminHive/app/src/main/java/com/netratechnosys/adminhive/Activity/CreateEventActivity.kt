package com.netratechnosys.adminhive.Activity

import android.annotation.SuppressLint
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.netratechnosys.adminhive.Adapter.SelectedImagesAdapter
import com.netratechnosys.adminhive.Const
import com.netratechnosys.adminhive.Fragment.EventsFragment
import com.netratechnosys.adminhive.Model.Event
import com.netratechnosys.adminhive.R
import com.netratechnosys.eventhive.Database.SupabaseHolder
import com.yalantis.ucrop.UCrop
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

class CreateEventActivity : AppCompatActivity() {
    private lateinit var btnBack: ImageView
    private lateinit var editEventName: EditText
    private lateinit var editDesc: EditText
    private lateinit var editPrice: EditText
    private lateinit var rvStartDate: RelativeLayout
    private lateinit var rvEndDate: RelativeLayout
    private lateinit var rvStartTime: RelativeLayout
    private lateinit var rvEndTime: RelativeLayout
    private lateinit var editLocation: EditText
    private lateinit var editOrganizer: EditText
    private lateinit var rvPickType: RelativeLayout
    private lateinit var llEventType: LinearLayout
    private lateinit var txtMusic: TextView
    private lateinit var txtStartDate: TextView
    private lateinit var txtEndDate: TextView
    private lateinit var txtStartTime: TextView
    private lateinit var txtEndTime: TextView
    private lateinit var txtArt: TextView
    private lateinit var txtTravel: TextView
    private lateinit var txtTech: TextView
    private lateinit var txtSports: TextView
    private lateinit var txtEventType: TextView
    private lateinit var rvUploadImg: RelativeLayout
    private lateinit var btnCreate: TextView
    private lateinit var rvSelectedImages: RecyclerView
    private lateinit var icGallery: ImageView
    private lateinit var adapter: SelectedImagesAdapter
    private val selectedImages = mutableListOf<Uri>()
    private val PICK_IMAGES_REQUEST = 1001
    private val UCROP_REQUEST_CODE = 69
    private val UCROP_ERROR_CODE = 96

    private var event: Event? = null

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_create_event)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main_scroll)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom + ime.bottom
            )
            insets
        }

        id()
        setupAutoScroll()

        btnBack.setOnClickListener { finish() }

        editDesc.setOnTouchListener { v, event ->
            v.parent.requestDisallowInterceptTouchEvent(true)
            false
        }

        picker()

        setupImageRecyclerView()

        val eventJson = intent.getStringExtra("event_data_json")
        event = eventJson?.let { Json.decodeFromString<Event>(it) }

        if (event != null) {
            // EDIT MODE
            findViewById<TextView>(R.id.heading).text = "Edit Event"
            populateFields(event!!)
            btnCreate.text = "Update"
            btnCreate.setOnClickListener { validation(isEdit = true) }
        } else {
            // CREATE MODE
            findViewById<TextView>(R.id.heading).text = "Create Event"
            btnCreate.text = "Create"
            btnCreate.setOnClickListener { validation(isEdit = false) }
        }
    }

    private fun populateFields(ev: Event) {
        editEventName.setText(ev.name)
        editDesc.setText(ev.description)
        editPrice.setText(String.format("%.2f", ev.price))
        editLocation.setText(ev.location)
        editOrganizer.setText(ev.organizer_name)
        txtEventType.text = ev.event_type

        val startParts = ev.start_date_time.split("T")
        val endParts = ev.end_date_time.split("T")

        fun formatDateForDisplay(rawDate: String): String {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val formatter = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
            val date: Date = parser.parse(rawDate) ?: return ""
            return formatter.format(date)
        }

        txtStartDate.text = formatDateForDisplay(startParts[0])
        txtStartDate.tag = startParts[0]

        txtEndDate.text = formatDateForDisplay(endParts[0])
        txtEndDate.tag = endParts[0]

        // ===== TIME =====
        fun formatTimeForDisplay(rawTime: String): String {
            val cleanTime = rawTime.substringBefore("+")
            val parser = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
            val formatter = SimpleDateFormat("hh:mm a", Locale.getDefault())
            val date: Date = parser.parse(cleanTime) ?: return ""
            return formatter.format(date)
        }

        fun formatTimeForTag(rawTime: String): String {
            val cleanTime = rawTime.substringBefore("+")
            val parser = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
            val date: Date = parser.parse(cleanTime) ?: return ""
            val dbFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
            return dbFormat.format(date)
        }

        txtStartTime.text = formatTimeForDisplay(startParts[1])
        txtStartTime.tag = formatTimeForTag(startParts[1])

        txtEndTime.text = formatTimeForDisplay(endParts[1])
        txtEndTime.tag = formatTimeForTag(endParts[1])

        ev.images.forEach { imageUrl ->
            try {
                val uri = Uri.parse(imageUrl)
                selectedImages.add(uri)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        adapter.notifyDataSetChanged()
    }

    private fun setupAutoScroll() {
        val scrollView = findViewById<ScrollView>(R.id.main_scroll)

        // List of all EditTexts
        val editTexts = listOf(editEventName, editDesc, editPrice, editLocation, editOrganizer)

        editTexts.forEach { editText ->
            editText.setOnFocusChangeListener { v, hasFocus ->
                if (hasFocus) {
                    scrollView.post {
                        scrollView.smoothScrollTo(0, v.top)
                    }
                }
            }
        }
    }

    private fun setupImageRecyclerView() {
        adapter = SelectedImagesAdapter(selectedImages) { uri ->
            selectedImages.remove(uri)
            adapter.notifyDataSetChanged()
        }
        rvSelectedImages.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        rvSelectedImages.adapter = adapter

        rvUploadImg.setOnClickListener {
            openGalleryForMultipleImages()
        }
    }

    private fun openGalleryForMultipleImages() {
        val intent = Intent(Intent.ACTION_GET_CONTENT)
        intent.type = "image/*"
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true) // Allow multiple selection
        startActivityForResult(Intent.createChooser(intent, "Select Images"), PICK_IMAGES_REQUEST)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        Log.d("Createevent", "onActivityResult called: requestCode=$requestCode, resultCode=$resultCode")

        when (requestCode) {
            PICK_IMAGES_REQUEST -> {
                if (resultCode == RESULT_OK && data != null) {
                    Log.d("Createevent", "Data received from gallery: $data")
                    data.clipData?.let { clip ->
                        val count = clip.itemCount
                        Log.d("Createevent", "Multiple images selected: $count")
                        for (i in 0 until count) {
                            val imageUri = clip.getItemAt(i).uri
                            Log.d("Createevent", "Launching crop for image $i: $imageUri")
                            startCrop(imageUri)
                        }
                    } ?: run {
                        data.data?.let { imageUri ->
                            Log.d("Createevent", "Single image selected: $imageUri")
                            startCrop(imageUri)
                        }
                    }
                }
            }

            UCROP_REQUEST_CODE -> {
                if (resultCode == RESULT_OK && data != null) {
                    val resultUri = UCrop.getOutput(data)
                    Log.d("Createevent", "Cropped image URI: $resultUri")
                    resultUri?.let {
                        selectedImages.add(it)
                        adapter.notifyDataSetChanged()
                    }
                } else if (resultCode == UCrop.RESULT_ERROR) {
                    val cropError = data?.let { UCrop.getError(it) }
                    Log.e("Createevent", "Crop error: ${cropError?.message}", cropError)
                    Toast.makeText(this, "Crop failed: ${cropError?.message}", Toast.LENGTH_SHORT).show()
                } else {
                    Log.d("Createevent", "Crop cancelled or data is null")
                }
            }
        }
    }

    private fun startCrop(sourceUri: Uri) {
        val destinationUri = Uri.fromFile(
            File(cacheDir, "cropped_${System.currentTimeMillis()}.jpg")
        )

        val options = UCrop.Options().apply {

            // Output
            setCompressionFormat(Bitmap.CompressFormat.JPEG)
            setCompressionQuality(90)

            // Crop UI
            setFreeStyleCropEnabled(true)
            setShowCropGrid(true)
            setCropGridStrokeWidth(2)
            setCropGridColor(Color.parseColor("#80FFFFFF"))

            setShowCropFrame(true)
            setCropFrameStrokeWidth(3)
            setCropFrameColor(Color.WHITE)

            setDimmedLayerColor(Color.parseColor("#B3000000")) // dim outside area
            setCircleDimmedLayer(false)

            // Toolbar UI
            setToolbarColor(ContextCompat.getColor(this@CreateEventActivity, R.color.white))
            setStatusBarColor(ContextCompat.getColor(this@CreateEventActivity, R.color.white))
            setToolbarWidgetColor(ContextCompat.getColor(this@CreateEventActivity, R.color.black))

            setToolbarTitle("Crop Image")
            setToolbarCancelDrawable(R.drawable.cancel)   // add your icon
            setToolbarCropDrawable(R.drawable.ic_check)     // add your icon

            // Bottom controls
            setHideBottomControls(false)
            setActiveControlsWidgetColor(ContextCompat.getColor(this@CreateEventActivity, R.color.purple_700))
            setRootViewBackgroundColor(ContextCompat.getColor(this@CreateEventActivity, R.color.white))
        }

        UCrop.of(sourceUri, destinationUri)
            .withAspectRatio(1f, 1f)
            .withMaxResultSize(1200, 1200)
            .withOptions(options)
            .start(this, UCROP_REQUEST_CODE)
    }


    private fun picker() {
        rvPickType.setOnClickListener {
            llEventType.visibility =
                if (llEventType.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }

        fun selectEvent(textView: TextView) {
            txtEventType.text = textView.text
            llEventType.visibility = View.GONE
        }

        txtMusic.setOnClickListener { selectEvent(txtMusic) }
        txtArt.setOnClickListener { selectEvent(txtArt) }
        txtTravel.setOnClickListener { selectEvent(txtTravel) }
        txtTech.setOnClickListener { selectEvent(txtTech) }
        txtSports.setOnClickListener { selectEvent(txtSports) }

        rvStartDate.setOnClickListener { showDatePickerStart() }
        rvEndDate.setOnClickListener { showDatePickerEnd() }
        rvStartTime.setOnClickListener { showTimePickerStart() }
        rvEndTime.setOnClickListener { showTimePickerEnd() }
    }

    private fun validation(isEdit: Boolean = false) {
            val const = Const(this)

            val eventName = editEventName.text.toString().trim()
            val desc = editDesc.text.toString().trim()
            val priceText = editPrice.text.toString().trim()
            val price = priceText.toDoubleOrNull() ?: 0.0

            val startDate = txtStartDate.tag?.toString() ?: ""
            val endDate = txtEndDate.tag?.toString() ?: ""
            val startTime = txtStartTime.tag?.toString() ?: ""
            val endTime = txtEndTime.tag?.toString() ?: ""

            val location = editLocation.text.toString().trim()
            val organizer = editOrganizer.text.toString().trim()
            val eventType = txtEventType.text.toString().trim()

            when {
                eventName.isEmpty() -> { const.ShowDialog("Please enter event name"); return }
                priceText.isEmpty() || price < 0 -> { const.ShowDialog("Invalid price"); return }
                startDate.isEmpty() || startTime.isEmpty() -> { const.ShowDialog("Select start date & time"); return }
                endDate.isEmpty() || endTime.isEmpty() -> { const.ShowDialog("Select end date & time"); return }
                location.isEmpty() -> { const.ShowDialog("Enter location"); return }
                organizer.isEmpty() -> { const.ShowDialog("Enter organizer"); return }
                eventType == "Choose event type" -> { const.ShowDialog("Select event type"); return }
                selectedImages.isEmpty() -> { const.ShowDialog("Select images"); return }
            }

            val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            val startDateTime = formatter.parse("$startDate $startTime")!!
            val endDateTime = formatter.parse("$endDate $endTime")!!

            if (!isEdit && startDateTime.before(Date())) {
                const.ShowDialog("Start date cannot be past")
                return
            }

            if (endDateTime.before(startDateTime)) {
                const.ShowDialog("End date must be after start")
                return
            }

            lifecycleScope.launch {
                try {
                    const.SetProgress(true)

                    // ===== IMAGE HANDLING =====
                    val finalImages = selectedImages.map { uri ->
                        if (uri.toString().startsWith("http")) {
                            uri.toString() // old image
                        } else {
                            uploadImageToSupabase(this@CreateEventActivity, uri)
                        }
                    }

                    val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.getDefault())

                    val updatedEvent = Event(
                        name = eventName,
                        description = desc,
                        price = price,
                        start_date_time = isoFormatter.format(startDateTime),
                        end_date_time = isoFormatter.format(endDateTime),
                        location = location,
                        organizer_name = organizer,
                        event_type = eventType,
                        images = finalImages
                    )

                    if (isEdit) {
                        updateEvent(updatedEvent)
                    } else {
                        addEvent(updatedEvent)
                    }

                } catch (e: Exception) {
                    const.SetProgress(false)
                    e.printStackTrace()
                }
            }
    }

    private suspend fun updateEvent(updatedEvent: Event) {
        try {
            Const(this@CreateEventActivity).SetProgress(true)

            val eventId = event?.id ?: throw IllegalStateException("Event ID is null")
            SupabaseHolder.client
                .from("add_event")
                .update(
                    {
                        set("name", updatedEvent.name)
                        set("description", updatedEvent.description)
                        set("price", updatedEvent.price)
                        set("start_date_time", updatedEvent.start_date_time)
                        set("end_date_time", updatedEvent.end_date_time)
                        set("location", updatedEvent.location)
                        set("organizer_name", updatedEvent.organizer_name)
                        set("event_type", updatedEvent.event_type)
                        set("images", updatedEvent.images)
                    }
                ) {
                    filter {
                        // make sure this matches your primary key column name exactly
                        eq("id", eventId)
                    }
                }


            Const(this@CreateEventActivity).SetProgress(false)
            Toast.makeText(this, "Event updated successfully!", Toast.LENGTH_LONG).show()
            finish()

        } catch (e: Exception) {
            Log.d("CreateEventActivity", "==========="+e.printStackTrace().toString())
            Const(this@CreateEventActivity).SetProgress(false)
            e.printStackTrace()
            Toast.makeText(this, "Failed to update event", Toast.LENGTH_LONG).show()
        }
    }

    suspend fun uploadImageToSupabase(context: Context, uri: Uri): String {
        try {
            // Convert InputStream to ByteArray
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: throw Exception("Failed to open image stream")
            val bytes = inputStream.readBytes()

            // Generate unique filename
            val fileName = "event_images/${UUID.randomUUID()}.jpg"

            // Upload to Supabase (will throw if fails)
            SupabaseHolder.client.storage
                .from("event_images")
                .upload(fileName, bytes)

            // Construct public URL manually
            val publicUrl =
                "https://ffnzaxoasoehbqkzinld.supabase.co/storage/v1/object/public/event_images/$fileName"

            return publicUrl

        } catch (e: Exception) {
            e.printStackTrace()
            throw e
        }
    }

    private fun addEvent(event: Event) {
        lifecycleScope.launch {
            try {
                Const(this@CreateEventActivity).SetProgress(true)

                // Insert event into Supabase
                SupabaseHolder.client
                    .from("add_event")    // table name
                    .insert(event)

                Const(this@CreateEventActivity).SetProgress(false)
                Toast.makeText(this@CreateEventActivity, "Event created successfully!", Toast.LENGTH_LONG).show()

//                supportFragmentManager.beginTransaction()
//                    .replace(R.id.fragment_layout, EventsFragment())
//                    .commit()

                finish()


            } catch (e: Exception) {
                Const(this@CreateEventActivity).SetProgress(false)
                Log.e("====event====", "Error creating event", e)
                Toast.makeText(this@CreateEventActivity, "Failed to create event", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun showDatePickerStart() {
        val c = Calendar.getInstance()
        val year = c.get(Calendar.YEAR)
        val month = c.get(Calendar.MONTH)
        val day = c.get(Calendar.DAY_OF_MONTH)

        DatePickerDialog(this, { _, selectedYear, selectedMonth, selectedDay ->
            // Format for display (optional)
            val display = "$selectedDay-${selectedMonth + 1}-$selectedYear"
            txtStartDate.text = display

            // Format for Supabase/Postgres
            val formattedForDb = String.format("%04d-%02d-%02d", selectedYear, selectedMonth + 1, selectedDay)
            txtStartDate.tag = formattedForDb  // store formatted date in tag or variable for database use
        }, year, month, day).show()
    }

    private fun showDatePickerEnd() {
        val c = Calendar.getInstance()
        val year = c.get(Calendar.YEAR)
        val month = c.get(Calendar.MONTH)
        val day = c.get(Calendar.DAY_OF_MONTH)

        DatePickerDialog(this, { _, selectedYear, selectedMonth, selectedDay ->
            // Format for display (optional)
            val display = "$selectedDay-${selectedMonth + 1}-$selectedYear"
            txtEndDate.text = display

            // Format for Supabase/Postgres
            val formattedForDb = String.format("%04d-%02d-%02d", selectedYear, selectedMonth + 1, selectedDay)
            txtEndDate.tag = formattedForDb  // store formatted date in tag or variable for database use
        }, year, month, day).show()
    }

    private fun showTimePickerStart() {
        val c = Calendar.getInstance()
        val hour = c.get(Calendar.HOUR_OF_DAY)
        val minute = c.get(Calendar.MINUTE)

        TimePickerDialog(this, { _, selectedHour, selectedMinute ->

            val calendar = Calendar.getInstance()
            calendar.set(Calendar.HOUR_OF_DAY, selectedHour)
            calendar.set(Calendar.MINUTE, selectedMinute)

            // Display format: 09:00 PM
            val displayFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
            txtStartTime.text = displayFormat.format(calendar.time)

            // DB format (24-hour): 21:00
            val dbFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
            txtStartTime.tag = dbFormat.format(calendar.time)

        }, hour, minute, false).show() // false = 12-hour format
    }

    private fun showTimePickerEnd() {
        val c = Calendar.getInstance()
        val hour = c.get(Calendar.HOUR_OF_DAY)
        val minute = c.get(Calendar.MINUTE)

        TimePickerDialog(this, { _, selectedHour, selectedMinute ->

            val calendar = Calendar.getInstance()
            calendar.set(Calendar.HOUR_OF_DAY, selectedHour)
            calendar.set(Calendar.MINUTE, selectedMinute)

            // Display format: 09:00 PM
            val displayFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
            txtEndTime.text = displayFormat.format(calendar.time)

            // DB format (24-hour): 21:00
            val dbFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
            txtEndTime.tag = dbFormat.format(calendar.time)

        }, hour, minute, false).show()
    }

    private fun id() {
        btnBack = findViewById(R.id.btnBack)
        editEventName = findViewById(R.id.editEventName)
        editDesc = findViewById(R.id.editDesc)
        editPrice = findViewById(R.id.editPrice)
        rvStartDate = findViewById(R.id.rvStartDate)
        rvEndDate = findViewById(R.id.rvEndDate)
        rvStartTime = findViewById(R.id.rvStartTime)
        rvEndTime = findViewById(R.id.rvEndTime)
        editLocation = findViewById(R.id.editLocation)
        editOrganizer = findViewById(R.id.editOrganizer)
        rvPickType = findViewById(R.id.rvPickType)
        llEventType = findViewById(R.id.llEventType)
        txtMusic = findViewById(R.id.txtMusic)
        txtArt = findViewById(R.id.txtArt)
        txtStartDate = findViewById(R.id.txtStartDate)
        txtEndDate = findViewById(R.id.txtEndDate)
        txtStartTime = findViewById(R.id.txtStartTime)
        txtEndTime = findViewById(R.id.txtEndTime)
        txtTravel = findViewById(R.id.txtTravel)
        txtTech = findViewById(R.id.txtTech)
        txtSports = findViewById(R.id.txtSports)
        txtEventType = findViewById(R.id.txtEventType)
        rvUploadImg = findViewById(R.id.rvUploadImg)
        btnCreate = findViewById(R.id.btnCreate)
        rvSelectedImages = findViewById(R.id.rvSelectedImages)
        icGallery = findViewById(R.id.icGallery)
    }
}
