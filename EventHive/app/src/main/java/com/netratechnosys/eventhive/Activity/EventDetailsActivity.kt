package com.netratechnosys.eventhive.Activity

import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.Handler
import android.text.TextUtils
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RatingBar
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.viewpager2.widget.ViewPager2
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.netratechnosys.eventhive.Adapter.InfiniteDrawableViewPagerAdapter
import com.netratechnosys.eventhive.Const
import com.netratechnosys.eventhive.Database.SupabaseHolder
import com.netratechnosys.eventhive.Fragment.AboutEventBottomSheet
import com.netratechnosys.eventhive.Fragment.ScheduleBottomSheetFragment
import com.netratechnosys.eventhive.Fragment.SeeAllBottomSheet
import com.netratechnosys.eventhive.Fragment.VenueBottomSheetFragment
import com.netratechnosys.eventhive.Model.GetEvent
import com.netratechnosys.eventhive.Model.PageItemDrawable
import com.netratechnosys.eventhive.Model.UserEventAction
import com.netratechnosys.eventhive.Model.UserEventActionUpsert
import com.netratechnosys.eventhive.R
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.realtime.selectAsFlow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

class EventDetailsActivity : AppCompatActivity() {

    // Views
    private lateinit var btnBack: ImageView
    private lateinit var bottomSheetBehavior: BottomSheetBehavior<View>
    private lateinit var viewPagerBanner: ViewPager2
    private lateinit var dotsLayout: LinearLayout
    private lateinit var dots: Array<ImageView?>
    private lateinit var seeAll: TextView
    private lateinit var readMore: TextView
    private lateinit var rvDateTime: RelativeLayout
    private lateinit var rvLocation: RelativeLayout
    private lateinit var btnBook: TextView
    private lateinit var const: Const

    // Handler for auto-slide
    private val slideHandler = Handler()
    private val slideInterval: Long = 2000 // 2 seconds
    private lateinit var event: GetEvent

    // Runnable for auto-sliding the ViewPager
    private val slideRunnable = object : Runnable {
        override fun run() {
            viewPagerBanner.setCurrentItem(viewPagerBanner.currentItem + 1, true)
            slideHandler.postDelayed(this, slideInterval)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_event_details)

        const = Const(this)   // ✅ INIT HERE

        checkUserSession()
        initViews()
        initBackButton()
        initSaveButton()
        initEventData()
        observeSaveStateRealtime()

        viewPagerBanner.isSaveEnabled = false
        Const(this).SetProgress(true) // show wait dialog

        preloadImagesToDrawables(event.images) { drawables ->
            runOnUiThread {
                // ✅ All images ready, now setup everything
                setupBottomSheet()
                lockViewPagerHeight() // 440dp fixed
                setupViewPagerWithDrawables(drawables)
                Const(this).SetProgress(false) // hide wait dialog
            }
        }

        btnBook.setOnClickListener {

            if (!const.isLoggedIn()) {
                const.ShowDialog("Please login to book tickets")
                startActivity(Intent(this, LoginActivity::class.java))
                return@setOnClickListener
            }

            val user = const.requireCurrentUser() // SAFE now

            val intent = Intent(this, TicketBookActivity::class.java)
            intent.putExtra("event", event)
            intent.putExtra("user_id", user.id) // 🔥 important for booking
            startActivity(intent)
        }
    }

//    private fun initRating() {
//
//        if (!const.isLoggedIn()) {
//            ratingBarEvent.isEnabled = false
//            tvRatingStatus.text = "Login to rate this event"
//            return
//        }
//
//        ratingBarEvent.setOnRatingBarChangeListener { _, rating, fromUser ->
//            if (!fromUser) return@setOnRatingBarChangeListener
//
//            tvRatingStatus.text = "You rated ⭐ $rating"
//
//            lifecycleScope.launch {
//                try {
//                    saveRating(rating)
//                } catch (e: Exception) {
//                    Log.e("rating", "Failed to save rating", e)
//                    tvRatingStatus.text = "Failed to save rating"
//                }
//            }
//        }
//    }

//    private suspend fun saveRating(rating: Float) {
//
//        val userId = const.requireCurrentUser().id!!
//        val eventId = event.id!!
//
//        SupabaseHolder.client
//            .from("user_event_actions")
//            .upsert(
//                listOf(
//                    UserEventActionUpsert(
//                        user_id = userId,
//                        event_id = eventId,
//                        rating = rating
//                    )
//                )
//            ) {
//                onConflict = "user_id,event_id"
//            }
//
//        Log.d("rating", "Rating saved: $rating for event $eventId")
//    }

//    @OptIn(SupabaseExperimental::class)
//    private fun observeRatingRealtime() {
//
//        val userId = const.requireCurrentUser().id!!
//
//        lifecycleScope.launch {
//            try {
//                SupabaseHolder.client
//                    .from("user_event_actions")
//                    .selectAsFlow(UserEventAction::eventId)
//                    .collect { actions ->
//
//                        val action = actions.find {
//                            it.userId == userId && it.eventId == event.id
//                        }
//
//                        val rating = action?.rating
//
//                        if (rating != null) {
//                            ratingBarEvent.rating = rating
//                            tvRatingStatus.text = "You rated ⭐ $rating"
//                        } else {
//                            tvRatingStatus.text = "Tap a star to rate"
//                        }
//                    }
//            } catch (e: Exception) {
//                Log.e("rating", "Realtime rating error", e)
//            }
//        }
//    }

    private fun checkUserSession() {
        if (!const.isLoggedIn()) {
            Log.e("user===", "No user logged in")

            const.ShowDialog("Please login to continue")

            Handler(mainLooper).postDelayed({
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }, 1500)

            return
        }

        // ✅ SAFE & SINGLE SOURCE OF TRUTH
        try {
            val user = const.requireCurrentUser()
            Log.d(
                "user===",
                "Logged in user → id=${user.id}, email=${user.email}"
            )
        } catch (e: IllegalStateException) {
            Log.e("user===", "Session corrupted, forcing logout", e)

            const.clearSession()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun lockViewPagerHeight() {
        val params = viewPagerBanner.layoutParams
        params.height = resources.getDimensionPixelSize(R.dimen.banner_height) // 440dp
        viewPagerBanner.layoutParams = params
    }


    private fun preloadImagesToDrawables(
        imageUrls: List<String>,
        onComplete: (List<Drawable>) -> Unit
    ) {
        if (imageUrls.isEmpty()) {
            onComplete(emptyList())
            return
        }

        val loadedDrawables = mutableListOf<Drawable>()
        var loadedCount = 0
        val total = imageUrls.size

        imageUrls.forEach { url ->
            Glide.with(this)
                .load(url)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .dontAnimate()
                .into(object : CustomTarget<Drawable>() {
                    override fun onResourceReady(
                        resource: Drawable,
                        transition: Transition<in Drawable>?
                    ) {
                        loadedDrawables.add(resource)
                        loadedCount++
                        if (loadedCount == total) {
                            onComplete(loadedDrawables)
                        }
                    }

                    override fun onLoadCleared(placeholder: Drawable?) {}
                    override fun onLoadFailed(errorDrawable: Drawable?) {
                        loadedCount++
                        if (loadedCount == total) {
                            onComplete(loadedDrawables)
                        }
                    }
                })
        }
    }


    // 🔹 Initialize views
    private fun initViews() {
        btnBack = findViewById(R.id.btnBack)
        viewPagerBanner = findViewById(R.id.viewPagerBanner)
        dotsLayout = findViewById(R.id.dotsLayout)
        seeAll = findViewById(R.id.seeAll)
        readMore = findViewById(R.id.readMore)
        rvDateTime = findViewById(R.id.rvDateTime)
        rvLocation = findViewById(R.id.rvLocation)
//        tvRatingStatus = findViewById(R.id.tvRatingStatus)
//        ratingBarEvent = findViewById(R.id.ratingBarEvent)
        btnBook=findViewById(R.id.btnBook)
    }

    // 🔹 Back button
    private fun initBackButton() {
        btnBack.setOnClickListener { finish() }
    }

    // 🔹 Save button logic with animation
    private fun initSaveButton() {
        val imgSave = findViewById<ImageView>(R.id.imgSave)
        var isSaved = false
        imgSave.setImageResource(if (isSaved) R.drawable.bookmark else R.drawable.saved)

        imgSave.setOnClickListener {
            isSaved = !isSaved
            imgSave.setImageResource(if (isSaved) R.drawable.bookmark else R.drawable.saved)

            // "Pop" animation
            imgSave.animate()
                .scaleX(1.2f).scaleY(1.2f).setDuration(100)
                .withEndAction { imgSave.animate().scaleX(1f).scaleY(1f).setDuration(100).start() }
                .start()
        }
    }

    // 🔹 Fetch event data from intent
    private fun initEventData() {
        event = intent.getParcelableExtra("event")!!
        Log.d("EventDetails", "Event name: ${event.name}")

        setEventDataToViews()

        val upcomingEvents = intent.getParcelableArrayListExtra<GetEvent>("upcomingEvents")
        Log.d("UpcomingEvents", "Fetched ${upcomingEvents?.size} events")
    }

    // 🔹 BottomSheet setup
    private fun setupBottomSheet() {
        val bottomSheet = findViewById<View>(R.id.bottomSheet)
        val screenHeight = resources.displayMetrics.heightPixels
        bottomSheetBehavior = BottomSheetBehavior.from(bottomSheet)
        bottomSheetBehavior.isHideable = false
        bottomSheetBehavior.isDraggable = true
        bottomSheet.layoutParams.height = (screenHeight * 0.8).toInt()
        bottomSheet.requestLayout()
        bottomSheet.post {
            bottomSheetBehavior.peekHeight = (screenHeight * 0.4).toInt()
            bottomSheetBehavior.state = BottomSheetBehavior.STATE_COLLAPSED
        }
    }

    private fun setupViewPagerWithDrawables(drawables: List<Drawable>) {
        val pageItems = drawables.map { PageItemDrawable(it) } // PageItemDrawable holds Drawable
        val adapter = InfiniteDrawableViewPagerAdapter(pageItems)
        viewPagerBanner.adapter = adapter
        viewPagerBanner.offscreenPageLimit = pageItems.size

        if (pageItems.size == 1) {
            slideHandler.removeCallbacks(slideRunnable)
            viewPagerBanner.isUserInputEnabled = false
            dotsLayout.visibility = View.GONE
            viewPagerBanner.setCurrentItem(0, false)
        } else {
            viewPagerBanner.isUserInputEnabled = true
            dotsLayout.visibility = View.VISIBLE
            setupDots(pageItems.size)

            val startPosition = Int.MAX_VALUE / 2 - (Int.MAX_VALUE / 2) % pageItems.size
            viewPagerBanner.setCurrentItem(startPosition, false)

            viewPagerBanner.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(position: Int) {
                    updateDots(position % pageItems.size)
                }
            })

            // Start auto-slide after first layout
            viewPagerBanner.post {
                slideHandler.postDelayed(slideRunnable, slideInterval)
            }
        }
    }

    // 🔹 Populate event data into views
    private fun setEventDataToViews() {
        val tvTitle = findViewById<TextView>(R.id.tvTitle)
        val tvDesc = findViewById<TextView>(R.id.tvDesc)
        val tvMainLocation = findViewById<TextView>(R.id.tvMainLocation)
        val tvUsername = findViewById<TextView>(R.id.tvUsername)
        val tvDate = findViewById<TextView>(R.id.tvDate)
        val dateTimeLocation = findViewById<TextView>(R.id.dateTimeLocation)
        val readMore = findViewById<TextView>(R.id.readMore)
        val tvType = findViewById<TextView>(R.id.tvType)
        val price = findViewById<TextView>(R.id.price)
        val ivSave = findViewById<ImageView>(R.id.imgSave)

        tvTitle.text = event.name
        tvDesc.text = event.description
        tvDesc.maxLines = 3
        tvDesc.ellipsize = TextUtils.TruncateAt.END
        tvMainLocation.text = event.location
        tvUsername.text = event.organizer_name
        tvType.text = event.event_type
        price.text = "₹${event.price}"

        // Initial save icon
        ivSave.setImageResource(if (event.is_save) R.drawable.bookmark else R.drawable.saved)

        // Save button click
        // Save button click
        ivSave.setOnClickListener {
            Log.d("savesavesave", "Save button clicked for event: ${event.id}, current state: ${event.is_save}")

            // 1️⃣ Toggle local state immediately
            event.is_save = !event.is_save
            Log.d("savesavesave", "Toggled local save state → ${event.is_save}")

            ivSave.setImageResource(if (event.is_save) R.drawable.bookmark else R.drawable.saved)
            Log.d("savesavesave", "Updated save icon immediately")

            // 2️⃣ Animation
            ivSave.animate()
                .scaleX(1.5f).scaleY(1.5f)
                .setDuration(150)
                .withEndAction {
                    ivSave.animate().scaleX(1f).scaleY(1f).setDuration(150).start()
                    Log.d("savesavesave", "Completed save icon pop animation")
                }.start()
            Log.d("savesavesave", "Started save icon pop animation")

            // 3️⃣ Update DB in background (user_event_actions)
            lifecycleScope.launch {
                try {
                    Log.d("savesavesave", "Starting toggleSaveForUser DB call for event: ${event.id}")
                    toggleSaveForUser(event)
                    Log.d("savesavesave", "toggleSaveForUser completed successfully for event: ${event.id}")
                } catch (e: Exception) {
                    e.printStackTrace()
                    Log.e("savesavesave", "toggleSaveForUser failed for event: ${event.id}, rolling back UI", e)

                    // Rollback UI if network fails
                    ivSave.post {
                        event.is_save = !event.is_save
                        ivSave.setImageResource(if (event.is_save) R.drawable.bookmark else R.drawable.saved)
                        Log.d("savesavesave", "Rolled back save state to ${event.is_save} due to failure")
                    }
                }
            }
        }

        // Read more -> AboutEventBottomSheet
        readMore.setOnClickListener {
            AboutEventBottomSheet.newInstance(event).show(supportFragmentManager, "AboutEventBottomSheet")
        }

        // Date/Time and Location bottom sheets
        rvDateTime.setOnClickListener {
            ScheduleBottomSheetFragment.newInstance(event).show(supportFragmentManager, "scheduleBottomSheet")
        }
        rvLocation.setOnClickListener {
            VenueBottomSheetFragment.newInstance(event).show(supportFragmentManager, "VenueBottomSheetFragment")
        }

        // See All
        seeAll.setOnClickListener {
            SeeAllBottomSheet().show(supportFragmentManager, "SeeAllBottomSheet")
        }

        // Format dates
        formatEventDates(dateTimeLocation, tvDate)
    }

    // 🔹 Format date strings nicely
    private fun formatEventDates(dateTimeLocation: TextView, tvDate: TextView) {
        val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.getDefault())
        val displayFormatter = SimpleDateFormat("EEE, dd MMM, h:mm a", Locale.getDefault())
        val timeFormatter = SimpleDateFormat("h:mm a", Locale.getDefault())

        try {
            val startDate = isoFormatter.parse(event.start_date_time)
            val endDate = isoFormatter.parse(event.end_date_time)

            dateTimeLocation.text = "${displayFormatter.format(startDate!!)} - ${displayFormatter.format(endDate!!)}"
            tvDate.text = "Gates open at ${timeFormatter.format(startDate)}"

        } catch (e: Exception) {
            dateTimeLocation.text = "${event.start_date_time} - ${event.end_date_time}"
            tvDate.text = "Gates open at ${event.start_date_time}"
            e.printStackTrace()
        }
    }

    @OptIn(SupabaseExperimental::class)
    private fun observeSaveStateRealtime() {
        val currentUserId = Const(this).requireCurrentUser().id
        Log.d("savesavesave", "Starting realtime observe for user: $currentUserId, event: ${event.id}")

        lifecycleScope.launch {
            try {
                SupabaseHolder.client
                    .from("user_event_actions")
                    .selectAsFlow(UserEventAction::eventId)
                    .collect { actions ->
                        val userActions = actions.filter { it.userId == currentUserId }
                        val action = userActions.find { it.eventId == event.id }
                        val isSaved = action?.isSave ?: false

                        if (event.is_save != isSaved) {
                            event.is_save = isSaved
                            val ivSave = findViewById<ImageView>(R.id.imgSave)
                            ivSave.post {
                                ivSave.setImageResource(
                                    if (isSaved) R.drawable.bookmark else R.drawable.saved
                                )
                            }
                        }
                    }
            } catch (e: CancellationException) {
                // Ignore; this is normal when activity is destroyed
                Log.d("savesavesave", "Realtime observe cancelled due to lifecycle")
            } catch (e: Exception) {
                Log.e("savesavesave", "Error in observeSaveStateRealtime", e)
            }
        }
    }

    // 🔹 Update is_save in DB for current user
    private suspend fun toggleSaveForUser(event: GetEvent) {
        val currentUserId = Const(this).requireCurrentUser().id!!
        Log.d("savesavesave", "Toggling save for event ${event.id}, user: $currentUserId, new state: ${event.is_save}")

        try {
            SupabaseHolder.client
                .from("user_event_actions")
                .upsert(
                    listOf(
                        UserEventActionUpsert(
                            user_id = currentUserId,
                            event_id = event.id!!,
                            is_save = event.is_save
                        )
                    )
                ) {
                    onConflict = "user_id,event_id" // ensures single row per user/event
                }

            Log.d("savesavesave", "Save state synced successfully: ${event.id} → ${event.is_save}")
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e("savesavesave", "Failed to sync save state for event ${event.id}: ${e.message}")
        }
    }

    // 🔹 Dots setup for ViewPager
    private fun setupDots(count: Int) {
        dots = Array(count) { null }
        dotsLayout.removeAllViews()
        for (i in 0 until count) {
            dots[i] = ImageView(this).apply {
                setImageResource(R.drawable.dot_inactive)
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                params.setMargins(8, 0, 8, 0)
                layoutParams = params
            }
            dotsLayout.addView(dots[i])
        }
        dots[0]?.setImageResource(R.drawable.dot_active)
    }

    // 🔹 Update active dot
    private fun updateDots(activePosition: Int) {
        for (i in dots.indices) {
            dots[i]?.setImageResource(if (i == activePosition) R.drawable.dot_active else R.drawable.dot_inactive)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        slideHandler.removeCallbacks(slideRunnable)
    }
}
