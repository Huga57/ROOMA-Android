package com.smk.rooma.ui.dashboard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.smk.rooma.Session
import com.smk.rooma.data.BookingRow
import com.smk.rooma.data.Repo
import com.smk.rooma.data.RoomWithUsage
import com.smk.rooma.data.User
import com.smk.rooma.databinding.FragmentDashboardBinding
import com.smk.rooma.databinding.ItemBookingBinding
import com.smk.rooma.ui.styleBadge
import com.smk.rooma.util.Formats
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            val context = requireContext()
            val user = Repo.user(context, Session.userId(context)) ?: return@launch
            val db = Repo.db(context)
            val today = Formats.todayIso()
            val now = Formats.nowTime()

            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(
                    db.roomDao().observeRooms(today, now),
                    db.bookingDao().observeAll()
                ) { rooms, bookings -> rooms to bookings }
                    .collect { (rooms, bookings) -> render(user, rooms, bookings) }
            }
        }
    }

    private fun render(user: User, rooms: List<RoomWithUsage>, bookings: List<BookingRow>) {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        val greeting = when {
            hour < 11 -> "Selamat pagi"
            hour < 15 -> "Selamat siang"
            hour < 18 -> "Selamat sore"
            else -> "Selamat malam"
        }

        binding.manageUsersButton.visibility =
            if (user.role == "admin") View.VISIBLE else View.GONE
        binding.manageUsersButton.setOnClickListener {
            (requireActivity() as com.smk.rooma.MainActivity).openUsers()
        }

        binding.greeting.text = "$greeting, ${user.name.split(" ").first()} 👋"
        binding.greetingSub.text = when (user.role) {
            "admin" -> "Ringkasan ketersediaan ruangan dan peminjaman sekolah hari ini."
            "teacher" -> "Pantau pengajuan peminjaman dan progres akademik siswa."
            else -> "Pantau ketersediaan ruangan dan progres akademik Anda."
        }

        val available = rooms.count { it.liveStatus == "available" }
        val pending = bookings.count { it.booking.status == "pending" }
        val approved = bookings.count { it.booking.status == "approved" }

        binding.statRooms.text = rooms.size.toString()
        binding.statAvailable.text = available.toString()
        binding.statPending.text = pending.toString()

        if (user.role == "student") {
            binding.statThirdLabel.text = "Booking Saya"
            binding.statThird.text = bookings.count { it.booking.userId == user.id }.toString()
        } else {
            binding.statThirdLabel.text = "Disetujui"
            binding.statThird.text = approved.toString()
        }

        // Jadwal hari ini
        binding.todayContainer.removeAllViews()
        val today = bookings.filter { it.booking.date == Formats.todayIso() }
        if (today.isEmpty()) {
            binding.todayContainer.addView(textRow("Tidak ada jadwal hari ini. Semua ruangan bebas."))
        } else {
            today.take(4).forEach { row -> binding.todayContainer.addView(bookingRow(row, showActions = false)) }
        }

        // Aktivitas terakhir
        binding.recentContainer.removeAllViews()
        bookings.take(4).forEach { row ->
            binding.recentContainer.addView(textRow("${row.roomName} • ${Formats.dateShort(row.booking.date)} • ${Formats.statusLabel(row.booking.status)}"))
        }
    }

    private fun textRow(text: String): View {
        val tv = android.widget.TextView(requireContext())
        tv.text = text
        tv.textSize = 12.5f
        tv.setTextColor(requireContext().getColor(com.smk.rooma.R.color.rooma_text_soft))
        tv.setPadding(4, 10, 4, 10)
        return tv
    }

    private fun bookingRow(row: BookingRow, showActions: Boolean): View {
        val item = ItemBookingBinding.inflate(layoutInflater, binding.todayContainer, false)
        item.bookingRoom.text = row.roomName
        item.bookingPurpose.text = row.booking.purpose
        item.bookingWhen.text = "${Formats.dateShort(row.booking.date)} • ${row.booking.startTime}–${row.booking.endTime}"
        item.bookingRequester.text = "Pemohon: ${row.userName}"
        styleBadge(item.bookingStatus, row.booking.status)
        item.bookingActions.visibility = if (showActions) View.VISIBLE else View.GONE
        return item.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
