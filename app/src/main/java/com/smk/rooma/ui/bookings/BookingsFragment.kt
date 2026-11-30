package com.smk.rooma.ui.bookings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.smk.rooma.R
import com.smk.rooma.Session
import com.smk.rooma.data.BookingRow
import com.smk.rooma.data.Repo
import com.smk.rooma.data.User
import com.smk.rooma.databinding.FragmentBookingsBinding
import com.smk.rooma.ui.Dialogs
import com.smk.rooma.ui.toast
import com.smk.rooma.util.Formats
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BookingsFragment : Fragment() {

    private var _binding: FragmentBookingsBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: BookingAdapter
    private var allBookings: List<BookingRow> = emptyList()
    private var filter: String = "all"
    private var user: User? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBookingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = BookingAdapter(
            onApprove = { approve(it) },
            onReject = { reject(it) },
            onCancel = { cancel(it) }
        )
        binding.bookingsList.layoutManager = LinearLayoutManager(requireContext())
        binding.bookingsList.adapter = adapter

        binding.filterChips.setOnCheckedStateChangeListener { _, checkedIds ->
            filter = when (checkedIds.firstOrNull()) {
                R.id.chipPending -> "pending"
                R.id.chipApproved -> "approved"
                R.id.chipRejected -> "rejected"
                R.id.chipCancelled -> "cancelled"
                else -> "all"
            }
            applyFilter()
        }

        binding.newBookingButton.setOnClickListener { openBookingForm() }

        viewLifecycleOwner.lifecycleScope.launch {
            val context = requireContext()
            val current = Repo.user(context, Session.userId(context)) ?: return@launch
            user = current
            adapter.isAdmin = current.role == "admin"
            adapter.currentUserId = current.id

            val dao = Repo.db(context).bookingDao()
            val flow = if (current.role == "admin") dao.observeAll() else dao.observeByUser(current.id)

            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                flow.collect { bookings ->
                    allBookings = bookings
                    applyFilter()
                }
            }
        }
    }

    private fun applyFilter() {
        val filtered = if (filter == "all") allBookings else allBookings.filter { it.booking.status == filter }
        adapter.submitList(filtered)
        binding.emptyText.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        binding.emptyText.text = when (filter) {
            "pending" -> "Tidak ada pengajuan yang menunggu."
            else -> "Belum ada data booking."
        }
    }

    private fun approve(row: BookingRow) {
        val admin = user ?: return
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Setujui peminjaman?")
            .setMessage("${row.roomName} • ${Formats.dateMedium(row.booking.date)} • ${row.booking.startTime}–${row.booking.endTime}")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Setujui") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    val result = Repo.approve(requireContext(), row.booking.id, admin.id)
                    toast(requireContext(), result.message)
                }
            }
            .show()
    }

    private fun reject(row: BookingRow) {
        val admin = user ?: return
        Dialogs.rejectForm(requireContext()) { reason ->
            viewLifecycleOwner.lifecycleScope.launch {
                val result = Repo.reject(requireContext(), row.booking.id, admin.id, reason)
                toast(requireContext(), result.message)
            }
        }
    }

    private fun cancel(row: BookingRow) {
        val current = user ?: return
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Batalkan booking?")
            .setMessage("${row.roomName} • ${Formats.dateMedium(row.booking.date)}")
            .setNegativeButton("Tidak", null)
            .setPositiveButton("Batalkan") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    val result = Repo.cancel(requireContext(), row.booking.id, current.id, current.role)
                    toast(requireContext(), result.message)
                }
            }
            .show()
    }

    private fun openBookingForm() {
        val current = user ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            val context = requireContext()
            val today = Formats.todayIso()
            val now = Formats.nowTime()
            val rooms = Repo.db(context).roomDao()
                .observeRooms(today, now)
                .first()
                .filter { it.room.status == "available" }

            if (rooms.isEmpty()) {
                toast(context, "Belum ada ruangan yang tersedia.")
                return@launch
            }

            Dialogs.bookingForm(context, rooms, null) { room, date, start, end, purpose, notes, participants ->
                viewLifecycleOwner.lifecycleScope.launch {
                    val result = Repo.createBooking(
                        context, room, current.id, date, start, end, purpose, notes, participants
                    )
                    toast(context, result.message)
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
