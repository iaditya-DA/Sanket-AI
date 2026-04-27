package com.sanketai.com

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.sanketai.com.databinding.ItemIncidentBinding
import java.text.SimpleDateFormat
import java.util.*

class IncidentAdapter(
    private var items: List<Map<String, Any>>,
    private val onClick: (Map<String, Any>) -> Unit
) : RecyclerView.Adapter<IncidentAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemIncidentBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemIncidentBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val data = items[position]
        val type = data["incident_detection"] as? String ?: "Unknown"

        holder.binding.apply {
            tvType.text = type
            tvSeverity.text = data["crash_severity"] as? String ?: "--"
            tvLocation.text = "📍 ${data["location_string"] as? String ?: "--"}"
            tvDate.text = formatDate(data["uploaded_at"] as? String)

            when (type) {
                "Collision" -> {
                    tvIcon.text = "💥"
                    colorBar.setBackgroundColor(Color.parseColor("#FF4D6D"))
                }
                "Near Collision" -> {
                    tvIcon.text = "⚠️"
                    colorBar.setBackgroundColor(Color.parseColor("#FFB347"))
                }
                else -> {
                    tvIcon.text = "✅"
                    colorBar.setBackgroundColor(Color.parseColor("#00C9A7"))
                }
            }

            root.setOnClickListener { onClick(data) }
        }
    }

    override fun getItemCount() = items.size

    fun updateList(newList: List<Map<String, Any>>) {
        items = newList
        notifyDataSetChanged()
    }

    private fun formatDate(isoTime: String?): String {
        if (isoTime == null) return "--"
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
            val out = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
            val date = sdf.parse(isoTime)
            out.format(date ?: Date())
        } catch (e: Exception) { "--" }
    }
}