package com.smk.rooma.ui.rooms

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
import com.smk.rooma.data.RoomWithUsage
import com.smk.rooma.data.User
import com.smk.rooma.databinding.FragmentRoomsBinding
import com.smk.rooma.ui.Dialogs
import com.smk.rooma.ui.toast
import com.smk.rooma.util.Formats
import kotlinx.coroutines.launch

class RoomsFragment : Fragment() {

    private var _binding: FragmentRoomsBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: RoomAdapter
    private var allRooms: List<RoomWithUsage> = emptyList()
    private var user: User? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRoomsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = RoomAdapter(
            onBook = { room -> openBookingForm(room.room.id) },
            onEdit = { room -> Dialogs.roomForm(requireContext(), room.room) { saveRoom(it, false) } },
            onDelete = { room -> confirmDelete(room) }
        )
        binding.roomsList.layoutManager = LinearLayoutManager(requireContext())
        binding.roomsList.adapter = adapter

        binding.searchInput.doAfterTextChanged { applyFilter() }

        binding.addRoomButton.setOnClickListener {
            Dialogs.roomForm(requireContext(), null) { saveRoom(it, true) }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            val context = requireContext()
            val current = Repo.user(context, Session.userId(context)) ?: return@launch
            user = current

            adapter.canManage = current.role == "admin"
            adapter.canBook = current.role != "student"
            binding.addRoomButton.visibility = if (current.role == "admin") View.VISIBLE else View.GONE

            val today = Formats.todayIso()
            val now = Formats.nowTime()

            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                Repo.db(context).roomDao().observeRooms(today, now).collect { rooms ->
                    allRooms = rooms
                    applyFilter()
                }
            }
        }
    }

    private fun applyFilter() {
        val query = binding.searchInput.text?.toString()?.trim()?.lowercase().orEmpty()
        val filtered = if (query.isEmpty()) {
            allRooms
        } else {
            allRooms.filter {
                it.room.name.lowercase().contains(query) ||
                    it.room.code.lowercase().contains(query) ||
                    it.room.building.lowercase().contains(query)
            }
        }

        adapter.submitList(filtered)
        binding.resultInfo.text = "Menampilkan ${filtered.size} dari ${allRooms.size} ruangan"
        binding.emptyText.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun saveRoom(room: com.smk.rooma.data.RoomEntity, isNew: Boolean) {
        viewLifecycleOwner.lifecycleScope.launch {
            val result = Repo.saveRoom(requireContext(), room, isNew)
            toast(requireContext(), result.message)
        }
    }

    private fun confirmDelete(room: RoomWithUsage) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Hapus ruangan?")
            .setMessage("Ruangan \"${room.room.name}\" akan dihapus permanen.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    val result = Repo.deleteRoom(requireContext(), room.room)
                    toast(requireContext(), result.message)
                }
            }
            .show()
    }

    private fun openBookingForm(roomId: Long) {
        viewLifecycleOwner.lifecycleScope.launch {
            val current = user ?: return@launch
            val rooms = allRooms.filter { it.room.status == "available" }
            if (rooms.isEmpty()) {
                toast(requireContext(), "Belum ada ruangan yang tersedia.")
                return@launch
            }
            Dialogs.bookingForm(requireContext(), rooms, roomId) { room, date, start, end, purpose, notes, participants ->
                viewLifecycleOwner.lifecycleScope.launch {
                    val result = Repo.createBooking(
                        requireContext(), room, current.id, date, start, end, purpose, notes, participants
                    )
                    toast(requireContext(), result.message)
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
