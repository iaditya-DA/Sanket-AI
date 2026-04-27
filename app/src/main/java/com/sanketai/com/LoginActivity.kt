package com.sanketai.com

import android.content.Intent
import android.os.Bundle
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.core.view.WindowCompat
import com.google.firebase.firestore.FirebaseFirestore
import java.security.MessageDigest
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat


class LoginActivity : AppCompatActivity() {

    private lateinit var etUsername       : EditText
    private lateinit var etPassword       : EditText
    private lateinit var btnLogin         : AppCompatButton
    private lateinit var progressBar      : ProgressBar
    private lateinit var tvError          : TextView
    private lateinit var ivTogglePassword : ImageView

    private var isPasswordVisible = false
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        // ── Views ──────────────────────────────
        etUsername       = findViewById(R.id.etUsername)
        etPassword       = findViewById(R.id.etPassword)
        btnLogin         = findViewById(R.id.btnLogin)
        progressBar      = findViewById(R.id.progressBar)
        tvError          = findViewById(R.id.tvError)
        ivTogglePassword = findViewById(R.id.ivTogglePassword)

        // ── Edge-to-edge + status bar transparent
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false

        // ── Root layout padding for system bars
        val root = findViewById<View>(R.id.rootLayout)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        // ── Password show/hide toggle
        ivTogglePassword.setOnClickListener {
            isPasswordVisible = !isPasswordVisible
            if (isPasswordVisible) {
                etPassword.transformationMethod = HideReturnsTransformationMethod.getInstance()
                ivTogglePassword.alpha = 1.0f
            } else {
                etPassword.transformationMethod = PasswordTransformationMethod.getInstance()
                ivTogglePassword.alpha = 0.4f
            }
            // Cursor end mein rakho
            etPassword.setSelection(etPassword.text.length)
        }

        // Login button
        btnLogin.setOnClickListener {
            val username = etUsername.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (username.isEmpty()) {
                showError("Username enter karo")
                return@setOnClickListener
            }
            if (password.isEmpty()) {
                showError("Password enter karo")
                return@setOnClickListener
            }

            loginUser(username, password)
        }

        // Keyboard Done button pe bhi login
        etPassword.setOnEditorActionListener { _, _, _ ->
            btnLogin.performClick()
            true
        }
    }

    private fun loginUser(username: String, password: String) {
        setLoading(true)

        val passwordHash = sha256(password)

        // Firestore 'users' collection mein check karo
        db.collection("users")
            .document(username)
            .get()
            .addOnSuccessListener { document ->
                setLoading(false)

                if (!document.exists()) {
                    showError("Username Dosen't Exists , create ur Id pass From DASHCAM")
                    return@addOnSuccessListener
                }

                val storedHash = document.getString("password_hash") ?: ""

                if (storedHash == passwordHash) {
                    // ✅ Login successful
                    saveLoggedInUser(username)
                    Toast.makeText(this, "Welcome, $username! 🚗", Toast.LENGTH_SHORT).show()

                    val intent = Intent(this, HomeActivity::class.java)
                    intent.putExtra("username", username)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    finish()
                } else {
                    showError("WRONG PASSWORD")
                }
            }
            .addOnFailureListener { e ->
                setLoading(false)
                showError("Connection error. Check Your INTERNET.")
            }
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private fun setLoading(loading: Boolean) {
        btnLogin.isEnabled     = !loading
        btnLogin.text          = if (loading) "Signing in..." else "Sign In"
        progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        tvError.visibility     = View.GONE
    }

    private fun showError(message: String) {
        tvError.text       = message
        tvError.visibility = View.VISIBLE
    }

    // SHA-256 — Python ke hashlib.sha256(password.encode()).hexdigest() se exactly match karta hai
    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    // Username SharedPreferences mein save karo — sab fragments use karenge
    private fun saveLoggedInUser(username: String) {
        getSharedPreferences("SanketAI", MODE_PRIVATE)
            .edit()
            .putString("logged_in_username", username)
            .apply()
    }
}