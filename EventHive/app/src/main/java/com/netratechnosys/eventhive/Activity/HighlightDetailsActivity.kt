package com.netratechnosys.eventhive.Activity

import android.app.Dialog
import android.os.Bundle
import android.util.Log
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.bumptech.glide.Glide
import com.netratechnosys.eventhive.Adapter.EventPhotoAdapter
import com.netratechnosys.eventhive.Adapter.ImageSliderAdapter
import com.netratechnosys.eventhive.Adapter.ThumbnailAdapter
import com.netratechnosys.eventhive.Const
import com.netratechnosys.eventhive.Database.SupabaseHolder
import com.netratechnosys.eventhive.Model.GetEvent
import com.netratechnosys.eventhive.Model.UserEventAction
import com.netratechnosys.eventhive.Model.UserEventActionUpsert
import com.netratechnosys.eventhive.R
import com.netratechnosys.eventhive.Utils.GridSpacingItemDecoration
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.realtime.selectAsFlow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.ceil

class HighlightDetailsActivity : AppCompatActivity() {

    private lateinit var recycleEventPhotos: RecyclerView
    private lateinit var btnBack: ImageView
    private lateinit var imgLike: ImageView
    private var isLiked = false
    private var likeRealtimeJob: Job? = null
    private lateinit var currentUserId: String
    private lateinit var tvRatingStatus : TextView
    private lateinit var ratingBarEvent: RatingBar
    private lateinit var event: GetEvent
    private lateinit var const: Const

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_highlight_details)

        // Handle window insets (status bar, navigation bar)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        const = Const(this) // <-- Add this line


        currentUserId = com.netratechnosys.eventhive.Const(this).requireCurrentUser().id.toString()

        btnBack = findViewById(R.id.btnBack)
        imgLike = findViewById(R.id.imgLike)
        recycleEventPhotos = findViewById(R.id.recycleEventPhotos)
        btnBack.setOnClickListener { finish() }

        tvRatingStatus=findViewById(R.id.tvRatingStatus)
        ratingBarEvent=findViewById(R.id.ratingBarEvent)

        event = intent.getParcelableExtra<GetEvent>("event")!!
        isLiked = event.is_like ?: false
        Log.d("EventDetails", "Event name: ${event.name}")
        setData()

        initRating()
        observeRatingRealtime()


        // Set initial like icon
        imgLike.setImageResource(if (isLiked) R.drawable.favorite_filled else R.drawable.favorite)

        imgLike.setOnClickListener {
            // Toggle state locally
            isLiked = !isLiked
            event.is_like = isLiked

            // Update UI immediately
            imgLike.setImageResource(if (isLiked) R.drawable.favorite_filled else R.drawable.favorite)

            // Scale animation
            imgLike.animate()
                .scaleX(1.2f).scaleY(1.2f).setDuration(100)
                .withEndAction {
                    imgLike.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
                }
                .start()

            // Update DB asynchronously
            lifecycleScope.launch {
                try {
                    updateIsLike(event)
                } catch (e: Exception) {
                    e.printStackTrace()
                    // Revert UI on DB failure
                    imgLike.post {
                        isLiked = !isLiked
                        event.is_like = isLiked
                        imgLike.setImageResource(if (isLiked) R.drawable.favorite_filled else R.drawable.favorite)
                    }
                }
            }
        }
    }

    private fun initRating() {

        if (!const.isLoggedIn()) {
            ratingBarEvent.isEnabled = false
            tvRatingStatus.text = "Login to rate this event"
            return
        }

        // Ensure minimum rating is 1
        val minRating = 1f
        if (ratingBarEvent.rating < minRating) {
            ratingBarEvent.rating = minRating
        }

        ratingBarEvent.setOnRatingBarChangeListener { _, rating, fromUser ->
            if (!fromUser) return@setOnRatingBarChangeListener

            // Enforce minimum
            val finalRating = if (rating < minRating) minRating else rating
            ratingBarEvent.rating = finalRating

            tvRatingStatus.text = "You rated ⭐ $finalRating"

            lifecycleScope.launch {
                try {
                    saveRating(finalRating)
                } catch (e: Exception) {
                    Log.e("rating", "Failed to save rating", e)
                    tvRatingStatus.text = "Failed to save rating"
                }
            }
        }
    }

    private suspend fun saveRating(rating: Float) {

        val userId = const.requireCurrentUser().id!!
        val eventId = event.id!!

        SupabaseHolder.client
            .from("user_event_actions")
            .upsert(
                listOf(
                    UserEventActionUpsert(
                        user_id = userId,
                        event_id = eventId,
                        rating = rating
                    )
                )
            ) {
                onConflict = "user_id,event_id"
            }

        Log.d("rating", "Rating saved: $rating for event $eventId")
    }

    @OptIn(SupabaseExperimental::class)
    private fun observeRatingRealtime() {
        val userId = const.requireCurrentUser().id!!

        lifecycleScope.launch {
            try {
                SupabaseHolder.client
                    .from("user_event_actions")
                    .selectAsFlow(UserEventAction::eventId)
                    .collect { actions ->
                        val action = actions.find { it.userId == userId && it.eventId == event.id }
                        val rating = action?.rating

                        if (rating != null) {
                            ratingBarEvent.rating = rating
                            tvRatingStatus.text = "You rated ⭐ $rating"
                        } else {
                            tvRatingStatus.text = "Tap a star to rate"
                        }
                    }
            } catch (e: Exception) {
                if (e !is CancellationException) {
                    Log.e("rating", "Realtime rating error", e)
                }
            }
        }
    }

    @OptIn(SupabaseExperimental::class)
    private fun observeLikeStateRealtime(eventId: Int) {
        likeRealtimeJob?.cancel() // cancel previous if any

        likeRealtimeJob = lifecycleScope.launch {
            try {
                SupabaseHolder.client
                    .from("user_event_actions")
                    .selectAsFlow(UserEventAction::eventId)
                    .collect { actions ->
                        val action = actions.find { it.userId == currentUserId && it.eventId == eventId }
                        val isLikedInDb = action?.isLike ?: false

                        if (event.is_like != isLikedInDb) {
                            Log.d("HighlightDetails", "Realtime like update: $isLikedInDb")
                            event.is_like = isLikedInDb
                            isLiked = isLikedInDb
                            imgLike.setImageResource(if (isLiked) R.drawable.favorite_filled else R.drawable.favorite)
                        }
                    }
            } catch (e: Exception) {
                if (e !is CancellationException) {
                    Log.e("HighlightDetails", "Error observing like state", e)
                } else {
                    Log.d("HighlightDetails", "Realtime job cancelled (normal on destroy)")
                }
            }
        }
    }

    private suspend fun updateIsLike(event: GetEvent) {
        try {
            SupabaseHolder.client
                .from("user_event_actions")
                .upsert(
                    listOf(
                        UserEventActionUpsert(
                            user_id = currentUserId,
                            event_id = event.id!!,
                            is_like = event.is_like
                        )
                    )
                ) { onConflict = "user_id,event_id" }

            Log.d("DB", "is_like synced successfully for ${event.name}")
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e("DB", "Failed to sync is_like: ${e.message}")
        }
    }

    private fun setData() {
        val imgView = findViewById<ImageView>(R.id.imgView)
        val txtTitle = findViewById<TextView>(R.id.txtTitle)
        val tvDesc = findViewById<TextView>(R.id.tvDesc)
        val recyclerPhotos = findViewById<RecyclerView>(R.id.recycleEventPhotos)

        txtTitle.text = event.name
        tvDesc.text = event.description

        if (event.images.isNotEmpty()) {
            Glide.with(this)
                .load(event.images[0])
                .placeholder(R.drawable.art)
                .into(imgView)
        }

        val spanCount = 3
        val spacing = resources.getDimensionPixelSize(R.dimen._8sdp)

        recyclerPhotos.layoutManager = GridLayoutManager(this, spanCount)
        recyclerPhotos.isNestedScrollingEnabled = false

        if (recyclerPhotos.itemDecorationCount == 0) {
            recyclerPhotos.addItemDecoration(GridSpacingItemDecoration(spanCount, spacing))
        }

        recyclerPhotos.adapter = EventPhotoAdapter(event.images) { clickedImage ->
            showImagePreviewDialog(clickedImage, event.images)
        }

        adjustRecyclerViewHeight(event.images.size, spanCount)
        // Start observing like state in realtime
        observeLikeStateRealtime(event.id!!)
    }

    private fun showImagePreviewDialog(clickedImage: String, imageList: List<String>) {
        val clickedPosition = imageList.indexOf(clickedImage)

        val dialog = Dialog(this, R.style.FullScreenDialogBlurTheme)
        dialog.setContentView(R.layout.dialog_image_preview)

        val viewPager = dialog.findViewById<ViewPager2>(R.id.mainImageView)
        val btnClose = dialog.findViewById<ImageView>(R.id.btnClose)
        val btnPrev = dialog.findViewById<ImageView>(R.id.btnPrev)
        val btnNext = dialog.findViewById<ImageView>(R.id.btnNext)
        val tvPageIndicator = dialog.findViewById<TextView>(R.id.tvPageIndicator)
        val thumbRecyclerView = dialog.findViewById<RecyclerView>(R.id.thumbRecyclerView)
        val tvName = dialog.findViewById<TextView>(R.id.tvNAme)

        val totalImages = imageList.size
        tvName.text = event.name

        // Main ViewPager
        viewPager.adapter = ImageSliderAdapter(imageList)
        viewPager.setCurrentItem(clickedPosition, false)
        updatePageIndicator(tvPageIndicator, clickedPosition, totalImages)

        // Thumbnails
        val thumbAdapter = ThumbnailAdapter(imageList, clickedPosition) { position ->
            viewPager.currentItem = position
        }
        thumbRecyclerView.adapter = thumbAdapter
        thumbRecyclerView.layoutManager = LinearLayoutManager(this, RecyclerView.HORIZONTAL, false)

        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                updatePageIndicator(tvPageIndicator, position, totalImages)
                thumbAdapter.setSelected(position)
                thumbRecyclerView.smoothScrollToPosition(position)
            }
        })

        btnPrev.setOnClickListener {
            val prev = viewPager.currentItem - 1
            if (prev >= 0) viewPager.currentItem = prev
        }

        btnNext.setOnClickListener {
            val next = viewPager.currentItem + 1
            if (next < totalImages) viewPager.currentItem = next
        }

        btnClose.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private fun updatePageIndicator(tvPageIndicator: TextView, position: Int, total: Int) {
        tvPageIndicator.text = "${position + 1}/$total"
    }

    private fun adjustRecyclerViewHeight(itemCount: Int, spanCount: Int) {
        val rowCount = ceil(itemCount / spanCount.toDouble()).toInt()
        val itemHeight = resources.getDimensionPixelSize(R.dimen._100sdp)
        val spacing = resources.getDimensionPixelSize(R.dimen._8sdp)
        val totalHeight = rowCount * itemHeight + (rowCount + 1) * spacing
        recycleEventPhotos.layoutParams.height = totalHeight
        recycleEventPhotos.requestLayout()
    }

    override fun onDestroy() {
        super.onDestroy()
        likeRealtimeJob?.cancel()
    }
}
