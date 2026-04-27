package com.sanketai.com

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.sanketai.com.databinding.FragmentHistoryBinding

class HistoryFragment : Fragment() {

    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!
    private val db = FirebaseFirestore.getInstance()

    private lateinit var adapter: IncidentAdapter
    private var allIncidents = listOf<Map<String, Any>>()
    private var currentFilter = "All"

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        setupChips()
        setupSearch()
        fetchIncidents()
    }

    private fun setupRecyclerView() {
        adapter = IncidentAdapter(emptyList()) { incident ->
            val intent = Intent(requireContext(), IncidentDetailActivity::class.java)
            intent.putExtra("incident_data", HashMap(incident))
            startActivity(intent)
        }
        binding.rvIncidents.layoutManager = LinearLayoutManager(requireContext())
        binding.rvIncidents.adapter = adapter
    }

    private fun setupChips() {
        val chips = listOf(
            binding.chipAll       to "All",
            binding.chipCollision to "Collision",
            binding.chipNear      to "Near Collision",
            binding.chipSafe      to "No Incident"
        )

        chips.forEach { (chip, filter) ->
            chip.setOnClickListener {
                currentFilter = filter
                chips.forEach { (c, _) ->
                    c.setBackgroundResource(R.drawable.chip_inactive)
                    c.setTextColor(android.graphics.Color.parseColor("#88FFFFFF"))
                }
                chip.setBackgroundResource(R.drawable.chip_active)
                chip.setTextColor(android.graphics.Color.parseColor("#FF4D6D"))
                applyFilter()
            }
        }
    }

    private fun setupSearch() {
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { applyFilter() }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    private fun applyFilter() {
        val query = binding.etSearch.text.toString().lowercase()
        var filtered = allIncidents

        if (currentFilter != "All") {
            filtered = filtered.filter {
                it["incident_detection"] as? String == currentFilter
            }
        }

        if (query.isNotEmpty()) {
            filtered = filtered.filter {
                val loc  = (it["location_string"]    as? String ?: "").lowercase()
                val type = (it["incident_detection"] as? String ?: "").lowercase()
                loc.contains(query) || type.contains(query)
            }
        }

        adapter.updateList(filtered)
        binding.tvTotalCount.text = "${filtered.size} total"
    }

    private fun fetchIncidents() {
        // ✅ Logged in user ka username lo
        val username = (requireActivity() as HomeActivity).loggedInUsername

        db.collection("incidents")
            .whereEqualTo("username", username)          // ✅ filter by user
            .orderBy("uploaded_at", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { documents ->
                allIncidents = documents.map { it.data }
                binding.tvTotalCount.text = "${allIncidents.size} total"
                adapter.updateList(allIncidents)
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}