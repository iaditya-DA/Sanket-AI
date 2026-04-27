    package com.sanketai.com

    import android.Manifest
    import android.content.pm.PackageManager
    import android.os.Build
    import android.os.Bundle
    import android.util.Log
    import androidx.appcompat.app.AppCompatActivity
    import androidx.core.app.ActivityCompat
    import androidx.core.view.WindowCompat
    import androidx.navigation.fragment.NavHostFragment
    import androidx.navigation.ui.setupWithNavController
    import com.google.firebase.messaging.FirebaseMessaging
    import com.sanketai.com.databinding.ActivityHomeBinding

    class HomeActivity : AppCompatActivity() {

        private lateinit var binding: ActivityHomeBinding

        // fragments ke liye username
        lateinit var loggedInUsername: String

        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)

            // edge to edge UI
            WindowCompat.setDecorFitsSystemWindows(window, false)
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.parseColor("#0D0D1A")

            binding = ActivityHomeBinding.inflate(layoutInflater)
            setContentView(binding.root)

            // username load
            loggedInUsername = getSharedPreferences("SanketAI", MODE_PRIVATE)
                .getString("logged_in_username", "") ?: ""

            requestNotificationPermission()

            getFCMToken()

            subscribeToTopic()   // ⭐ important

            setupNavigation()
        }

        private fun setupNavigation() {

            val navHostFragment = supportFragmentManager
                .findFragmentById(R.id.navHostFragment) as NavHostFragment

            val navController = navHostFragment.navController

            binding.bottomNav.setupWithNavController(navController)
        }

        // Android 13 notification permission
        private fun requestNotificationPermission() {

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

                if (ActivityCompat.checkSelfPermission(
                        this,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {

                    ActivityCompat.requestPermissions(
                        this,
                        arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                        1001
                    )
                }
            }
        }

        // FCM Token generate
        private fun getFCMToken() {

            FirebaseMessaging.getInstance().token
                .addOnCompleteListener { task ->

                    if (!task.isSuccessful) {
                        Log.e("FCM", "Token generation failed")
                        return@addOnCompleteListener
                    }

                    val token = task.result
                    Log.d("FCM_TOKEN", token)
                }
        }

        // ⭐ Topic subscription (NO TOKEN MANAGEMENT NEEDED)
        private fun subscribeToTopic() {

            FirebaseMessaging.getInstance().subscribeToTopic("collision_alert")
                .addOnCompleteListener { task ->

                    if (task.isSuccessful) {
                        Log.d("FCM", "Subscribed to collision_alert topic")
                    } else {
                        Log.d("FCM", "Topic subscription failed")
                    }
                }
        }
    }