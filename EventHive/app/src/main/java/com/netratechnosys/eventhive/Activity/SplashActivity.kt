package com.netratechnosys.eventhive.Activity

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.animation.AlphaAnimation
import android.view.animation.Animation
import android.view.animation.ScaleAnimation
import android.widget.ImageView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.netratechnosys.eventhive.Const
import com.netratechnosys.eventhive.R

class SplashActivity : AppCompatActivity() {
    private lateinit var logo: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_splash)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        logo = findViewById(R.id.logo)

        val fade = AlphaAnimation(0f, 1f).apply {
            duration = 1200
            fillAfter = true
        }

        val scale = ScaleAnimation(
            0.7f, 1f,   // X scale
            0.7f, 1f,   // Y scale
            Animation.RELATIVE_TO_SELF, 0.5f,
            Animation.RELATIVE_TO_SELF, 0.5f
        ).apply {
            duration = 1200
            fillAfter = true
        }

        logo.startAnimation(fade)
        logo.startAnimation(scale)

        Handler(Looper.getMainLooper()).postDelayed({

            val prefs = getSharedPreferences("MyAppPrefs", MODE_PRIVATE)
            val loginType = prefs.getString("login_type", null)

            Log.d("++++", "loginType=$loginType")

            if (loginType == null) {
                // 🔐 NOT logged in
                val intent = Intent(this, WelcomeActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
            } else {
                // ✅ Logged in
                val intent = Intent(this, DashboardActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
            }

            finish()

        }, 2000)

        Log.e("==kuku", "onCreate: " + Const(this@SplashActivity).GetUser())

    }
}