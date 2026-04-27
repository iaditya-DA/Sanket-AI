package com.sanketai.com

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.github.mikephil.charting.animation.Easing
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.data.*
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.sanketai.com.databinding.FragmentHomeBinding
import java.text.SimpleDateFormat
import java.util.*

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val db = FirebaseFirestore.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupPieChart()
        setupBarChart()
        fetchDataFromFirebase()
    }

    private fun setupPieChart() {
        binding.pieChart.apply {
            description.isEnabled = false
            isDrawHoleEnabled = true
            holeRadius = 55f
            setHoleColor(Color.TRANSPARENT)
            transparentCircleRadius = 60f
            setTransparentCircleColor(Color.TRANSPARENT)
            setDrawEntryLabels(false)

            legend.apply {
                isEnabled = true
                textColor = Color.WHITE
                textSize = 11f
                formSize = 10f
                form = Legend.LegendForm.CIRCLE
                xEntrySpace = 12f
                yEntrySpace = 4f
                orientation = Legend.LegendOrientation.VERTICAL
                horizontalAlignment = Legend.LegendHorizontalAlignment.RIGHT
                verticalAlignment = Legend.LegendVerticalAlignment.CENTER
                setDrawInside(false)
            }
        }
    }

    private fun setupBarChart() {
        binding.barChart.apply {
            description.isEnabled = false
            setDrawGridBackground(false)
            setDrawBorders(false)
            setPinchZoom(false)
            setScaleEnabled(false)
            isDoubleTapToZoomEnabled = false
            setExtraOffsets(8f, 8f, 8f, 8f)
            setFitBars(true)

            axisRight.isEnabled = false

            axisLeft.apply {
                isEnabled = true
                textColor = Color.WHITE
                textSize = 10f
                setDrawGridLines(true)
                gridColor = Color.parseColor("#22FFFFFF")
                axisMinimum = 0f
                axisMaximum = 4f
                labelCount = 4
                setDrawAxisLine(false)
                setValueFormatter(object : com.github.mikephil.charting.formatter.ValueFormatter() {
                    override fun getFormattedValue(value: Float): String {
                        return when (value) {
                            3f -> "💥"
                            2f -> "⚠️"
                            1f -> "✅"
                            else -> ""
                        }
                    }
                })
            }

            xAxis.apply {
                isEnabled = true
                textColor = Color.WHITE
                textSize = 9f
                setDrawGridLines(false)
                setDrawAxisLine(false)
                position = com.github.mikephil.charting.components.XAxis.XAxisPosition.BOTTOM
            }

            legend.apply {
                isEnabled = true
                textColor = Color.WHITE
                textSize = 11f
                formSize = 10f
                form = Legend.LegendForm.CIRCLE
                horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
                verticalAlignment = Legend.LegendVerticalAlignment.BOTTOM
                orientation = Legend.LegendOrientation.HORIZONTAL
                xEntrySpace = 16f
            }
        }
    }

    private fun fetchDataFromFirebase() {
        // ✅ Logged in user ka username lo
        val username = (requireActivity() as HomeActivity).loggedInUsername

        db.collection("incidents")
            .whereEqualTo("username", username)          // ✅ filter by user
            .orderBy("uploaded_at", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { documents ->
                var collisions = 0
                var nearMiss = 0
                var safe = 0
                var totalVehicles = 0
                val recentList = mutableListOf<Map<String, Any>>()

                for (doc in documents) {
                    val data = doc.data
                    recentList.add(data)
                    val type = data["incident_detection"] as? String ?: ""
                    val vehicles = (data["vehicles"] as? Long)?.toInt() ?: 0
                    totalVehicles += vehicles
                    when (type) {
                        "Collision"      -> collisions++
                        "Near Collision" -> nearMiss++
                        else             -> safe++
                    }
                }

                binding.tvCollisions.text = collisions.toString()
                binding.tvNearMiss.text   = nearMiss.toString()
                binding.tvSafe.text       = safe.toString()
                binding.tvVehicles.text   = totalVehicles.toString()

                if (recentList.isNotEmpty()) {
                    val loc = recentList[0]["location_string"] as? String ?: "Unknown"
                    binding.tvLocation.text = "📍 $loc"
                }

                updatePieChart(collisions, nearMiss, safe)
                updateBarChart(recentList.take(7))
                updateRecentCards(recentList)
            }
            .addOnFailureListener {
                binding.tvLocation.text = "📍 Firebase error"
            }
    }

    private fun updatePieChart(collisions: Int, nearMiss: Int, safe: Int) {
        val total = collisions + nearMiss + safe

        fun pct(value: Int): String {
            if (total == 0) return "0%"
            return "${(value * 100 / total)}%"
        }

        val entries = listOf(
            PieEntry(collisions.toFloat(), "Collision ${pct(collisions)}"),
            PieEntry(nearMiss.toFloat(),   "Near Miss ${pct(nearMiss)}"),
            PieEntry(safe.toFloat(),       "Safe ${pct(safe)}")
        )

        val dataSet = PieDataSet(entries, "").apply {
            colors = listOf(
                Color.parseColor("#FF4D6D"),
                Color.parseColor("#FFB347"),
                Color.parseColor("#00C9A7")
            )
            sliceSpace = 3f
            selectionShift = 6f
            setDrawValues(false)
        }

        binding.pieChart.data = PieData(dataSet)
        binding.pieChart.animateY(1000, Easing.EaseInOutQuad)
        binding.pieChart.invalidate()
    }

    private fun updateBarChart(incidents: List<Map<String, Any>>) {
        val entries = incidents.mapIndexed { index, data ->
            val value = when (data["incident_detection"] as? String) {
                "Collision"      -> 3f
                "Near Collision" -> 2f
                else             -> 1f
            }
            BarEntry(index.toFloat(), value)
        }

        val colors = incidents.map { data ->
            when (data["incident_detection"] as? String) {
                "Collision"      -> Color.parseColor("#FF4D6D")
                "Near Collision" -> Color.parseColor("#FFB347")
                else             -> Color.parseColor("#00C9A7")
            }
        }

        binding.barChart.xAxis.valueFormatter =
            com.github.mikephil.charting.formatter.IndexAxisValueFormatter(
                incidents.mapIndexed { index, _ -> "#${index + 1}" }
            )

        val dataSet = BarDataSet(entries, "Incidents").apply {
            this.colors = colors
            setDrawValues(false)
            stackLabels = arrayOf("Collision", "Near Miss", "Safe")
        }

        val legendEntries = listOf(
            com.github.mikephil.charting.components.LegendEntry().apply {
                label = "Collision"
                formColor = Color.parseColor("#FF4D6D")
                form = Legend.LegendForm.CIRCLE
            },
            com.github.mikephil.charting.components.LegendEntry().apply {
                label = "Near Miss"
                formColor = Color.parseColor("#FFB347")
                form = Legend.LegendForm.CIRCLE
            },
            com.github.mikephil.charting.components.LegendEntry().apply {
                label = "Safe"
                formColor = Color.parseColor("#00C9A7")
                form = Legend.LegendForm.CIRCLE
            }
        )

        binding.barChart.legend.setCustom(legendEntries)
        binding.barChart.data = BarData(dataSet).apply { barWidth = 0.6f }
        binding.barChart.animateY(1000)
        binding.barChart.invalidate()
    }

    private fun updateRecentCards(incidents: List<Map<String, Any>>) {
        if (incidents.isNotEmpty()) {
            val first = incidents[0]
            binding.tvRecent1Type.text     = first["incident_detection"] as? String ?: "--"
            binding.tvRecent1Location.text = "📍 ${first["location_string"] as? String ?: "--"}"
            binding.tvRecent1Time.text     = formatTime(first["uploaded_at"] as? String)
        }
        if (incidents.size > 1) {
            val second = incidents[1]
            binding.tvRecent2Type.text     = second["incident_detection"] as? String ?: "--"
            binding.tvRecent2Location.text = "📍 ${second["location_string"] as? String ?: "--"}"
            binding.tvRecent2Time.text     = formatTime(second["uploaded_at"] as? String)
        }
    }

    private fun formatTime(isoTime: String?): String {
        if (isoTime == null) return "--"
        return try {
            val sdf  = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
            val date = sdf.parse(isoTime)
            val diff = (System.currentTimeMillis() - (date?.time ?: 0)) / 60000
            when {
                diff < 60   -> "${diff}m ago"
                diff < 1440 -> "${diff / 60}h ago"
                else        -> "${diff / 1440}d ago"
            }
        } catch (e: Exception) { "--" }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}