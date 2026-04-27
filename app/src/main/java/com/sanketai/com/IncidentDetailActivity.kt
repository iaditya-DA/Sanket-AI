package com.sanketai.com

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import com.sanketai.com.databinding.ActivityIncidentDetailBinding
import java.text.SimpleDateFormat
import java.util.*

class IncidentDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityIncidentDetailBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT

        binding = ActivityIncidentDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        @Suppress("UNCHECKED_CAST")
        val data = intent.getSerializableExtra("incident_data") as? HashMap<String, Any>

        if (data != null) populateData(data)

        binding.tvBack.setOnClickListener { finish() }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun loadMap(lat: Double, lon: Double) {
        val mapHtml = """
            <!DOCTYPE html>
            <html>
            <head>
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"/>
                <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
                <style>
                    * { margin:0; padding:0; }
                    #map { width:100vw; height:100vh; }
                </style>
            </head>
            <body>
                <div id="map"></div>
                <script>
                    var map = L.map('map', {
                        zoomControl: false,
                        attributionControl: false
                    }).setView([$lat, $lon], 15);

                    L.tileLayer('https://{s}.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}{r}.png', {
                        attribution: '© CartoDB',
                        subdomains: 'abcd',
                        maxZoom: 19
                    }).addTo(map);

                    var icon = L.divIcon({
                        html: '<div style="font-size:28px;margin-top:-14px;margin-left:-10px;">📍</div>',
                        className: '',
                        iconSize: [20, 20]
                    });

                    L.marker([$lat, $lon], {icon: icon}).addTo(map);

                    L.circle([$lat, $lon], {
                        color: '#FF4D6D',
                        fillColor: '#FF4D6D',
                        fillOpacity: 0.15,
                        radius: 100
                    }).addTo(map);
                </script>
            </body>
            </html>
        """.trimIndent()

        binding.webViewMap.apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.cacheMode = WebSettings.LOAD_DEFAULT
            webViewClient = WebViewClient()
            loadDataWithBaseURL(
                "https://openstreetmap.org",
                mapHtml,
                "text/html",
                "UTF-8",
                null
            )
        }
    }

    private fun populateData(data: Map<String, Any>) {
        val type      = data["incident_detection"] as? String ?: "Unknown"
        val severity  = data["crash_severity"]     as? String ?: "--"
        val location  = data["location_string"]    as? String ?: "Unknown"
        val timestamp = data["uploaded_at"]        as? String ?: ""
        val egoCar    = data["ego_car_involved"]   as? Boolean ?: false
        val frame     = data["incident_frame"]?.toString() ?: "--"
        val caption   = data["caption"]            as? String ?: ""
        val reason    = data["reason"]             as? String ?: ""
        val videoUrl  = data["video_url"]          as? String ?: ""
        val pdfUrl    = data["pdf_url"]            as? String ?: ""   // ✅ PDF URL
        val lat       = (data["lat"] as? Double) ?: 0.0
        val lon       = (data["lon"] as? Double) ?: 0.0

        // Map
        if (lat != 0.0 && lon != 0.0) {
            loadMap(lat, lon)
            binding.tvMapLocation.text = "📍 $location"
        } else {
            binding.tvMapLocation.text = "📍 $location"
            binding.webViewMap.loadData(
                "<html><body style='background:#0a0a1a;display:flex;align-items:center;" +
                        "justify-content:center;height:100vh'>" +
                        "<p style='color:#555;font-family:sans-serif;font-size:14px'>" +
                        "Location unavailable</p></body></html>",
                "text/html", "UTF-8"
            )
        }

        // Subtitle
        binding.tvDetailSub.text = "${formatDate(timestamp)} · Frame #$frame"

        // Severity badge
        when (type) {
            "Collision" -> {
                binding.tvSeverityBadge.text = "💥 Collision Detected"
                binding.tvSeverityBadge.setTextColor(Color.parseColor("#FF4D6D"))
            }
            "Near Collision" -> {
                binding.tvSeverityBadge.text = "⚠️ Near Collision"
                binding.tvSeverityBadge.setTextColor(Color.parseColor("#FFB347"))
            }
            else -> {
                binding.tvSeverityBadge.text = "✅ No Incident"
                binding.tvSeverityBadge.setTextColor(Color.parseColor("#00C9A7"))
            }
        }

        // Details
        binding.tvDetailType.text     = type
        binding.tvDetailSeverity.text = severity
        binding.tvDetailEgoCar.text   = if (egoCar) "Yes" else "No"
        binding.tvDetailFrame.text    = frame

        // Stats
        binding.tvStatVehiclesCount.text = "🚗 ${data["vehicles"]   ?: 0}"
        binding.tvStatPedestrians.text   = "🚶 ${data["pedestrians"] ?: 0}"
        binding.tvStatAnimals.text       = "🐾 ${data["animals"]    ?: 0}"
        binding.tvStatBicyclists.text    = "🚲 ${data["bicyclists"] ?: 0}"

        // Contacts
        binding.tvContact1.text = data["emergency_contact_1_name"] as? String ?: "--"
        binding.tvContact2.text = data["emergency_contact_2_name"] as? String ?: "--"

        // Narrative
        binding.tvNarrative.text = if (caption.isNotEmpty()) "$caption\n\n$reason" else reason

        // ✅ Video button
        if (videoUrl.isNotEmpty()) {
            binding.btnPlayVideo.visibility = View.VISIBLE
            binding.btnPlayVideo.setOnClickListener {
                val intent = Intent(this, VideoPlayerActivity::class.java)
                intent.putExtra("video_url", videoUrl)
                startActivity(intent)
            }
        } else {
            binding.btnPlayVideo.visibility = View.GONE
        }

        // ✅ PDF button — Firebase Storage URL browser mein open karo
        if (pdfUrl.isNotEmpty()) {
            binding.btnViewPdf.visibility = View.VISIBLE
            binding.btnViewPdf.setOnClickListener {
                val intent = Intent(this, PdfViewerActivity::class.java)
                intent.putExtra("pdf_url", pdfUrl)
                startActivity(intent)
            }
        } else {
            binding.btnViewPdf.visibility = View.GONE
        }
    }

    private fun formatDate(isoTime: String): String {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
            val out = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
            out.format(sdf.parse(isoTime) ?: Date())
        } catch (e: Exception) { "--" }
    }
}