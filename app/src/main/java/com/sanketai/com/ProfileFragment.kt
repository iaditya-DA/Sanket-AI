package com.sanketai.com

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.sanketai.com.databinding.FragmentProfileBinding
import java.text.SimpleDateFormat
import java.util.*

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private val db = FirebaseFirestore.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        fetchProfileData()
        setupLogout()
    }

    private fun setupLogout() {
        binding.btnLogout.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Logout")
                .setMessage("Confirm Logout ?")
                .setPositiveButton("Logout") { _, _ ->
                    // SharedPreferences clear karo
                    requireActivity()
                        .getSharedPreferences("SanketAI", android.content.Context.MODE_PRIVATE)
                        .edit()
                        .clear()
                        .apply()

                    // LoginActivity pe bhejo — back stack clear
                    val intent = Intent(requireContext(), LoginActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    requireActivity().finish()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun fetchProfileData() {
        val username = (requireActivity() as HomeActivity).loggedInUsername

        // Username turant set karo
        binding.tvProfileName.text    = username
        binding.tvProfileInitial.text = username.firstOrNull()?.uppercaseChar()?.toString() ?: "U"
        binding.tvInfoUsername.text   = username

        db.collection("incidents")
            .whereEqualTo("username", username)
            .orderBy("uploaded_at", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { documents ->
                if (documents.isEmpty) return@addOnSuccessListener

                val allDocs = documents.map { it.data }
                val latest  = allDocs[0]

                val total      = allDocs.size
                val collisions = allDocs.count { it["incident_detection"] == "Collision" }
                val safe       = allDocs.count {
                    it["incident_detection"] != "Collision" &&
                            it["incident_detection"] != "Near Collision"
                }

                binding.tvTotalIncidents.text  = total.toString()
                binding.tvTotalCollisions.text = collisions.toString()
                binding.tvTotalSafe.text       = safe.toString()

                binding.tvInfoLocation.text     = latest["location_string"]  as? String ?: "--"
                binding.tvInfoLastIncident.text = formatDate(latest["uploaded_at"] as? String)

                binding.tvContact1Name.text  = latest["emergency_contact_1_name"]  as? String ?: "--"
                binding.tvContact1Phone.text = latest["emergency_contact_1_phone"] as? String ?: "--"
                binding.tvContact2Name.text  = latest["emergency_contact_2_name"]  as? String ?: "--"
                binding.tvContact2Phone.text = latest["emergency_contact_2_phone"] as? String ?: "--"
            }
    }

    private fun formatDate(isoTime: String?): String {
        if (isoTime == null) return "--"
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
            val out = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
            out.format(sdf.parse(isoTime) ?: Date())
        } catch (e: Exception) { "--" }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null;
    }
}