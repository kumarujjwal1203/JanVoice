package com.example.janvoice

import android.os.Bundle
import android.view.View
import android.view.animation.AnimationUtils
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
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

        // Setup BottomNavigationView with NavController
        binding.bottomNavigation.setupWithNavController(navController)
        
        // Remove background to show BottomAppBar's shape/notch
        binding.bottomNavigation.background = null

        // FAB Click Animation and Navigation
        binding.fabCreate.setOnClickListener {
            // Bounce animation
            val bounceAnim = AnimationUtils.loadAnimation(this, R.anim.fab_bounce)
            it.startAnimation(bounceAnim)
            
            navController.navigate(R.id.navigation_create)
        }

        // FAB Load Animation
        val scaleUp = AnimationUtils.loadAnimation(this, R.anim.fab_scale_up)
        binding.fabCreate.startAnimation(scaleUp)

        navController.addOnDestinationChangedListener { _, destination, _ ->
            when (destination.id) {
                R.id.navigation_home, R.id.navigation_notifications, 
                R.id.navigation_profile, R.id.navigation_status -> {
                    binding.bottomAppBar.visibility = View.VISIBLE
                    binding.fabCreate.show()
                }
                else -> {
                    binding.bottomAppBar.visibility = View.GONE
                    binding.fabCreate.hide()
                }
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }
    }
}