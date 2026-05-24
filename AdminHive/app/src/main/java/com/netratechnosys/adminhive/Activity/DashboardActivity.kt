package com.netratechnosys.adminhive.Activity

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.netratechnosys.adminhive.Const
import com.netratechnosys.adminhive.Fragment.AdminChatListFragment
import com.netratechnosys.adminhive.Fragment.CouponsFragment
import com.netratechnosys.adminhive.Fragment.EventsFragment
import com.netratechnosys.adminhive.Fragment.HomeFragment
import com.netratechnosys.adminhive.Model.User
import com.netratechnosys.adminhive.R
import com.netratechnosys.adminhive.databinding.ActivityDashboardBinding
import com.netratechnosys.eventhive.Database.SupabaseHolder
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch

class DashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDashboardBinding
    private lateinit var toggle: ActionBarDrawerToggle

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        loadAdminProfile()

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false)

        toggle = ActionBarDrawerToggle(
            this,
            binding.drawerLayout,
            binding.toolbar,
            R.string.open,
            R.string.close
        )

        toggle.drawerArrowDrawable.setColor(resources.getColor(R.color.btnBackground, theme))

        binding.drawerLayout.addDrawerListener(toggle)
        toggle.syncState()


        setupDrawer()
        setupBottomBar()

        if (savedInstanceState == null) {
            loadFragment(HomeFragment())
        }
    }

    private fun setToolbarTitle(title: String) {
        binding.toolbarTitle.text = title
    }

    private fun setupDrawer() {
        binding.navigationView.setNavigationItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_bookings -> {
                    val intent = Intent(this, BookingAndParticipantsActivity::class.java)
                    startActivity(intent)
                }

                R.id.nav_notifications -> {
                    val intent = Intent(this, PushnotificationsActivity::class.java)
                    startActivity(intent)
                }

                R.id.nav_logout -> {
                    Const(this).ShowDialog2("Are you sure about Logout?"){
                        logout()
                    }
                }
            }

            binding.drawerLayout.closeDrawer(GravityCompat.START)
            true
        }
    }

    private fun loadAdminProfile() {

        val prefs = getSharedPreferences("MyAppPrefs", MODE_PRIVATE)
        val email = prefs.getString("user_email", null) ?: return

        lifecycleScope.launch {
            try {
                val user = SupabaseHolder.client
                    .from("users")
                    .select {
                        filter {
                            eq("email", email)
                            eq("is_admin", true)
                        }
                    }
                    .decodeSingleOrNull<User>()

                if (user != null) {
                    // Set name and email in drawer header
                    val headerView = binding.navigationView.getHeaderView(0)
                    val nameText: TextView = headerView.findViewById(R.id.user_name)
                    val emailText: TextView = headerView.findViewById(R.id.user_email)
                    nameText.text = user.fname+" "+user.lname  // assuming User class has 'name' field
                    emailText.text = user.email
                }
            } catch (e: Exception) {
                Log.e("DashboardActivity", "Failed to load admin profile: ${e.message}")
            }
        }
    }

    private fun logout() {
        val prefs = getSharedPreferences("MyAppPrefs", MODE_PRIVATE)
        prefs.edit().clear().apply()  // Clear saved login info
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }

    private fun setupBottomBar() {
        binding.bottomBar.setOnItemSelectedListener { position ->
            when (position) {
                0 -> loadFragment(HomeFragment(), "Dashboard")
                1 -> loadFragment(EventsFragment(), "Recent Events")
                2 -> loadFragment(AdminChatListFragment(),"Support")
                3 -> loadFragment(CouponsFragment(), "Coupons")
            }
        }
    }

    private fun loadFragment(fragment: androidx.fragment.app.Fragment, title: String? = null) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_layout, fragment)
            .commit()

        title?.let { setToolbarTitle(it) }
    }

    override fun onBackPressed() {
        if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
            binding.drawerLayout.closeDrawer(GravityCompat.START)
        } else {
            super.onBackPressed()
        }
    }
}
