package com.example.janvoice.ui.activities

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.animation.AnimationUtils
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.janvoice.R
import com.example.janvoice.databinding.ActivitySplashBinding
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.janvoice.ui.activities.MainActivity

@SuppressLint("CustomSplashScreen")
class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding
    private val TAG = "SplashActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val bounceAnimation = AnimationUtils.loadAnimation(this, R.anim.bounce)
        binding.ivLogo.startAnimation(bounceAnimation)

        if (checkGooglePlayServices()) {
            lifecycleScope.launch {
                delay(2000)
                val currentUser = FirebaseAuth.getInstance().currentUser
                try {
                    if (currentUser != null) {
                        val intent = Intent(this@SplashActivity, MainActivity::class.java)
                        startActivity(intent)
                    } else {
                        val intent = Intent(this@SplashActivity, AuthActivity::class.java)
                        startActivity(intent)
                    }
                    finish()
                } catch (e: Exception) {
                    Log.e(TAG, "Navigation error: ${e.message}")
                    Toast.makeText(this@SplashActivity, "Failed to launch screen", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun checkGooglePlayServices(): Boolean {
        val googleApiAvailability = GoogleApiAvailability.getInstance()
        val resultCode = googleApiAvailability.isGooglePlayServicesAvailable(this)
        if (resultCode != ConnectionResult.SUCCESS) {
            if (googleApiAvailability.isUserResolvableError(resultCode)) {
                googleApiAvailability.getErrorDialog(this, resultCode, 2404)?.show()
            } else {
                Log.e(TAG, "This device is not supported by Google Play Services.")
                Toast.makeText(this, "This device is not supported", Toast.LENGTH_LONG).show()
                finish()
            }
            return false
        }
        return true
    }
}
