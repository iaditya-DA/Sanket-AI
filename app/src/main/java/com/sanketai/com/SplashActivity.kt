package com.sanketai.com

import android.animation.ValueAnimator
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.animation.AnimationUtils
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import com.sanketai.com.databinding.ActivitySplashBinding

class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT

        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        startAnimations()
    }

    private fun startAnimations() {

        val logoAnim = AnimationUtils.loadAnimation(this, R.anim.logo_anim)
        binding.logoImage.startAnimation(logoAnim)
        binding.glowView.startAnimation(logoAnim)

        val textAnim = AnimationUtils.loadAnimation(this, R.anim.text_anim)
        binding.appName.startAnimation(textAnim)
        binding.tagline.startAnimation(textAnim)

        val barAnim = AnimationUtils.loadAnimation(this, R.anim.bar_anim)
        binding.loadingBg.startAnimation(barAnim)
        binding.loadingBar.startAnimation(barAnim)

        animateLoadingBar()

        // 🔹 3 sec baad login check karo
        binding.root.postDelayed({
            checkLoginStatus()
        }, 3000)
    }

    private fun animateLoadingBar() {

        val maxWidth = resources.getDimensionPixelSize(R.dimen.loading_bar_width)

        val animator = ValueAnimator.ofInt(0, maxWidth)
        animator.duration = 1800
        animator.startDelay = 1200

        animator.addUpdateListener { anim ->
            val params = binding.loadingBar.layoutParams
            params.width = anim.animatedValue as Int
            binding.loadingBar.layoutParams = params
        }

        animator.start()
    }

    // 🔹 Login verify
    private fun checkLoginStatus() {

        val prefs = getSharedPreferences("SanketAI", MODE_PRIVATE)

        val username = prefs.getString("logged_in_username", null)

        if (!username.isNullOrEmpty()) {

            // user already logged in
            startActivity(Intent(this, HomeActivity::class.java))

        } else {

            // user not logged in
            startActivity(Intent(this, LoginActivity::class.java))
        }

        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }
}