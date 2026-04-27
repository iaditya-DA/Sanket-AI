package com.sanketai.com

import android.graphics.Color
import android.os.Bundle
import android.text.TextUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AlphaAnimation
import android.view.animation.Animation
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.sanketai.com.databinding.FragmentAlertsBinding
import com.sanketai.com.databinding.ItemAlertBinding
import java.text.SimpleDateFormat
import java.util.*

class AlertsFragment : Fragment() {

    private var _binding: FragmentAlertsBinding? = null
    private val binding get() = _binding!!

    private val db = FirebaseFirestore.getInstance()
    private var listener: ListenerRegistration? = null
    private var allAlerts = listOf<Map<String, Any>>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAlertsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.rvAlerts.layoutManager = LinearLayoutManager(requireContext())

        animateLiveDot()
        setupRealtimeListener()
    }

    private fun animateLiveDot() {
        val blink = AlphaAnimation(1f, 0f).apply {
            duration = 600
            repeatMode = Animation.REVERSE
            repeatCount = Animation.INFINITE
        }
        binding.liveDot.startAnimation(blink)
    }

    private fun setupRealtimeListener() {

        val username = (requireActivity() as HomeActivity).loggedInUsername

        listener = db.collection("incidents")
            .whereEqualTo("username", username)
            .orderBy("uploaded_at", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snapshots, _ ->

                if (snapshots == null) return@addSnapshotListener

                allAlerts = snapshots.documents.mapNotNull { it.data }

                binding.tvAlertCount.text = "${allAlerts.size} active"

                binding.rvAlerts.adapter = AlertAdapter(allAlerts)
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        listener?.remove()
        _binding = null
    }
}

class AlertAdapter(
    private val items: List<Map<String, Any>>
) : RecyclerView.Adapter<AlertAdapter.VH>() {

    inner class VH(val binding: ItemAlertBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemAlertBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return VH(binding)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {

        val data = items[position]

        val alertType = data["incident_detection"] as? String ?: "Unknown"
        val fullMessage = data["crash_severity"] as? String ?: "No details"

        val cleanMessage = fullMessage.replace(Regex("^\\d+\\.\\s*"), "")

        holder.binding.apply {

            tvAlertType.text = alertType

            tvAlertDescription.text = cleanMessage
            tvAlertDescription.maxLines = 3
            tvAlertDescription.ellipsize = TextUtils.TruncateAt.END

            tvAlertLocation.text =
                "📍 ${data["location_string"] as? String ?: "--"}"

            tvAlertUser.text =
                "👤 ${data["username"] as? String ?: "--"}"

            tvAlertTime.text =
                formatTime(data["uploaded_at"] as? String)

            when (alertType.lowercase()) {

                "collision" -> {
                    tvAlertIcon.text = "💥"
                    tvAlertSeverity.text = "HIGH"
                    tvAlertSeverity.setTextColor(Color.parseColor("#FF4D6D"))
                }

                "near collision" -> {
                    tvAlertIcon.text = "⚠️"
                    tvAlertSeverity.text = "MEDIUM"
                    tvAlertSeverity.setTextColor(Color.parseColor("#FFB347"))
                }

                else -> {
                    tvAlertIcon.text = "✅"
                    tvAlertSeverity.text = "SAFE"
                    tvAlertSeverity.setTextColor(Color.parseColor("#00C9A7"))
                }
            }
        }
    }

    private fun formatTime(isoTime: String?): String {

        if (isoTime == null) return "--"

        return try {

            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
            val date = sdf.parse(isoTime)

            val diff = (System.currentTimeMillis() - (date?.time ?: 0)) / 60000

            when {
                diff < 60 -> "${diff}m ago"
                diff < 1440 -> "${diff / 60}h ago"
                else -> "${diff / 1440}d ago"
            }

        } catch (e: Exception) {
            "--"
        }
    }
}