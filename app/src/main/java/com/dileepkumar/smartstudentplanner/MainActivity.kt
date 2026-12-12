package com.dileepkumar.smartstudentplanner

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.navigation.NavController
import androidx.navigation.NavOptions
import androidx.navigation.fragment.NavHostFragment
import com.dileepkumar.smartstudentplanner.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permission granted or denied handled gracefully */ }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Handle edge-to-edge window insets on the root view so that top status bar
        // and camera cutout padding, as well as bottom navigation bar padding,
        // are reliably applied to avoid any overlapping.
        ViewCompat.setOnApplyWindowInsetsListener(binding.rootMainLayout) { _, windowInsets ->
            val statusBarInsets = windowInsets.getInsets(
                WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val navBarInsets = windowInsets.getInsets(WindowInsetsCompat.Type.navigationBars())
            binding.appBarLayout.updatePadding(top = statusBarInsets.top)
            binding.bottomNavigation.updatePadding(bottom = navBarInsets.bottom)
            windowInsets
        }

        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navController = navHostFragment.navController

        // Smooth bottom navigation with saved state and instant tab switching
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            if (item.itemId == navController.currentDestination?.id) {
                return@setOnItemSelectedListener true
            }

            val navOptions = NavOptions.Builder()
                .setLaunchSingleTop(true)
                .setPopUpTo(R.id.navigation_dashboard, inclusive = false, saveState = true)
                .setRestoreState(true)
                .build()

            try {
                navController.navigate(item.itemId, null, navOptions)
                true
            } catch (e: Exception) {
                try {
                    navController.navigate(item.itemId)
                    true
                } catch (e2: Exception) {
                    false
                }
            }
        }

        binding.bottomNavigation.setOnItemReselectedListener { item ->
            if (navController.currentDestination?.id != item.itemId) {
                navController.popBackStack(item.itemId, inclusive = false)
            }
        }

        // Keep bottom navigation item selection in sync with current destination
        navController.addOnDestinationChangedListener { _, destination, _ ->
            val menu = binding.bottomNavigation.menu
            for (i in 0 until menu.size()) {
                val item = menu.getItem(i)
                if (item.itemId == destination.id) {
                    item.isChecked = true
                    break
                }
            }
        }

        // Top bar buttons
        binding.btnNavStudyTimer.setOnClickListener {
            navController.navigate(R.id.navigation_study_timer)
        }

        binding.btnNavSubjects.setOnClickListener {
            navController.navigate(R.id.navigation_subjects)
        }

        binding.btnNavSettings.setOnClickListener {
            navController.navigate(R.id.navigation_settings)
        }

        // Handle target tab if opened from a notification
        val targetTab = intent.getStringExtra("TARGET_TAB")
        if (targetTab != null) {
            when (targetTab) {
                "timetable" -> navController.navigate(R.id.navigation_timetable)
                "attendance" -> navController.navigate(R.id.navigation_attendance)
                "tasks" -> navController.navigate(R.id.navigation_tasks)
                "timer", "alarm" -> navController.navigate(R.id.navigation_study_timer)
            }
        }

        checkNotificationPermission()
    }

    private fun checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
