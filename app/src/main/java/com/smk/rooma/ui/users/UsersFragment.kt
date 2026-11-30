package com.smk.rooma.ui.users

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.smk.rooma.Session
import com.smk.rooma.data.Repo
import com.smk.rooma.data.SchoolClass
import com.smk.rooma.data.User
import com.smk.rooma.databinding.FragmentUsersBinding
import com.smk.rooma.ui.Dialogs
import com.smk.rooma.ui.toast
import kotlinx.coroutines.launch

class UsersFragment : Fragment() {

    private var _binding: FragmentUsersBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: UserAdapter
    private var allUsers: List<User> = emptyList()
    private var classes: List<SchoolClass> = emptyList()
    private var currentUser: User? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentUsersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = UserAdapter { user -> showActions(user) }
        binding.usersList.layoutManager = LinearLayoutManager(requireContext())
        binding.usersList.adapter = adapter

        binding.searchInput.doAfterTextChanged { applyFilter() }

        binding.addUserButton.setOnClickListener {
            Dialogs.userForm(requireContext(), classes, null) { user, password -> save(user, password, true) }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            val context = requireContext()
            val me = Repo.user(context, Session.userId(context)) ?: return@launch
            currentUser = me

            if (me.role != "admin") {
                binding.addUserButton.visibility = View.GONE
            }

            classes = Repo.db(context).userDao().classes()
            adapter.setClassNames(classes.associate { it.id to it.name })

            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                Repo.db(context).userDao().observeAll().collect { users ->
                    allUsers = users
                    applyFilter()
                }
            }
        }
    }

    private fun applyFilter() {
        val query = binding.searchInput.text?.toString()?.trim()?.lowercase().orEmpty()
        val filtered = if (query.isEmpty()) {
            allUsers
        } else {
            allUsers.filter {
                it.name.lowercase().contains(query) ||
                    it.email.lowercase().contains(query) ||
                    it.identifier.lowercase().contains(query)
            }
        }
        adapter.submitList(filtered)
        binding.emptyText.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showActions(user: User) {
        val options = arrayOf("Edit data", if (user.isActive) "Nonaktifkan akun" else "Aktifkan akun", "Hapus pengguna")

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(user.name)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> Dialogs.userForm(requireContext(), classes, user) { updated, password ->
                        save(updated, password, false)
                    }
                    1 -> viewLifecycleOwner.lifecycleScope.launch {
                        val result = Repo.toggleUser(requireContext(), user)
                        toast(requireContext(), result.message)
                    }
                    else -> confirmDelete(user)
                }
            }
            .show()
    }

    private fun confirmDelete(user: User) {
        if (user.id == currentUser?.id) {
            toast(requireContext(), "Anda tidak dapat menghapus akun sendiri.")
            return
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Hapus pengguna?")
            .setMessage("Akun ${user.name} akan dihapus permanen.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    val result = Repo.deleteUser(requireContext(), user)
                    toast(requireContext(), result.message)
                }
            }
            .show()
    }

    private fun save(user: User, password: String?, isNew: Boolean) {
        viewLifecycleOwner.lifecycleScope.launch {
            val result = Repo.saveUser(requireContext(), user, password, isNew)
            toast(requireContext(), result.message)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
