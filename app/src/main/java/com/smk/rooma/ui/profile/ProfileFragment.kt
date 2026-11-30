package com.smk.rooma.ui.profile

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.smk.rooma.LoginActivity
import com.smk.rooma.Session
import com.smk.rooma.data.Repo
import com.smk.rooma.databinding.FragmentProfileBinding
import com.smk.rooma.util.Formats
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            val context = requireContext()
            val user = Repo.user(context, Session.userId(context)) ?: return@launch
            val classes = Repo.db(context).userDao().classes()

            binding.profileInitials.text = Formats.initials(user.name)
            binding.profileName.text = user.name
            binding.profileRole.text = Formats.roleLabel(user.role)
            binding.profileEmail.text = "Email: ${user.email}"
            binding.profileIdentifier.text = "NIP/NIS: ${user.identifier.ifBlank { "-" }}"

            val className = classes.firstOrNull { it.id == user.classId }?.name
            binding.profileClass.text = "Kelas: ${className ?: "-"}"
            binding.profilePhone.text = "Telepon: ${user.phone.ifBlank { "-" }}"
        }

        binding.logoutButton.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Keluar dari akun?")
                .setMessage("Anda perlu login kembali untuk membuka aplikasi.")
                .setNegativeButton("Batal", null)
                .setPositiveButton("Keluar") { _, _ ->
                    Session.clear(requireContext())
                    val intent = Intent(requireContext(), LoginActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    requireActivity().finish()
                }
                .show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
