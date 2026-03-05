package com.example.janvoice.ui.activities

import android.os.Bundle
import android.view.View
import android.view.animation.AnimationUtils
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.example.janvoice.R
import com.example.janvoice.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.navHostFragment) as NavHostFragment
        val navController = navHostFragment.navController

        // Setup bottom navigation with nav controller
        binding.bottomNavigation.setupWithNavController(navController)
        
        // Remove background to allow BottomAppBar to show through
        binding.bottomNavigation.background = null

        // FAB Animation on load
        val scaleUp = AnimationUtils.loadAnimation(this, R.anim.fab_scale_up)
        binding.fabCreate.startAnimation(scaleUp)

        binding.fabCreate.setOnClickListener {
            // FAB Bounce Animation
            val bounce = AnimationUtils.loadAnimation(this, R.anim.fab_bounce)
            binding.fabCreate.startAnimation(bounce)
            
            navController.navigate(R.id.navigation_create)
        }

        // Add tab switching animation
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            if (item.itemId == R.id.navigation_placeholder) return@setOnItemSelectedListener false
            
            val view = binding.bottomNavigation.findViewById<View>(item.itemId)
            view?.startAnimation(AnimationUtils.loadAnimation(this, R.anim.nav_item_click))
            
            // Explicitly handle all navigation items defined in bottom_nav_menu.xml
            when (item.itemId) {
                R.id.navigation_home -> {
                    navController.navigate(R.id.navigation_home)
                    true
                }
                R.id.navigation_notifications -> {
                    navController.navigate(R.id.navigation_notifications)
                    true
                }
                R.id.navigation_status -> {
                    navController.navigate(R.id.navigation_status)
                    true
                }
                R.id.navigation_profile -> {
                    navController.navigate(R.id.navigation_profile)
                    true
                }
                else -> false
            }
        }

        navController.addOnDestinationChangedListener { _, destination, _ ->
            when (destination.id) {
                R.id.navigation_home, R.id.navigation_notifications, 
                R.id.navigation_status, R.id.navigation_profile -> {
                    binding.bottomAppBar.visibility = View.VISIBLE
                    binding.fabCreate.show()
                }
                else -> {
                    binding.bottomAppBar.visibility = View.GONE
                    binding.fabCreate.hide()
                }
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            
            // Adjust padding to account for the keyboard (IME)
            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                if (ime.bottom > 0) ime.bottom else 0
            )
            insets
        }
    }
}