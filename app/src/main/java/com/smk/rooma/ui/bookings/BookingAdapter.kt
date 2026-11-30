package com.smk.rooma.ui.bookings

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.smk.rooma.data.BookingRow
import com.smk.rooma.databinding.ItemBookingBinding
import com.smk.rooma.ui.styleBadge
import com.smk.rooma.util.Formats

class BookingAdapter(
    private val onApprove: (BookingRow) -> Unit,
    private val onReject: (BookingRow) -> Unit,
    private val onCancel: (BookingRow) -> Unit
) : ListAdapter<BookingRow, BookingAdapter.VH>(DIFF) {

    var isAdmin: Boolean = false
    var currentUserId: Long = 0L

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<BookingRow>() {
            override fun areItemsTheSame(a: BookingRow, b: BookingRow) = a.booking.id == b.booking.id
            override fun areContentsTheSame(a: BookingRow, b: BookingRow) = a == b
        }
    }

    inner class VH(val binding: ItemBookingBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemBookingBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        val booking = item.booking

        holder.binding.bookingRoom.text = item.roomName

        if (booking.notes.isBlank()) {
            holder.binding.bookingPurpose.text = booking.purpose
        } else {
            val text = android.text.SpannableString("${booking.purpose}\n${booking.notes}")
            val start = booking.purpose.length + 1
            text.setSpan(
                android.text.style.RelativeSizeSpan(0.88f),
                start, text.length,
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            text.setSpan(
                android.text.style.ForegroundColorSpan(
                    androidx.core.content.ContextCompat.getColor(
                        holder.binding.root.context, com.smk.rooma.R.color.rooma_muted
                    )
                ),
                start, text.length,
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            holder.binding.bookingPurpose.text = text
        }
        holder.binding.bookingWhen.text =
            "${Formats.dateMedium(booking.date)} • ${booking.startTime}–${booking.endTime}"
        holder.binding.bookingRequester.text =
            "Pemohon: ${item.userName}${item.userClass?.let { " • $it" } ?: ""}"

        styleBadge(holder.binding.bookingStatus, booking.status)

        val hasReason = booking.status == "rejected" && booking.rejectionReason.isNotBlank()
        holder.binding.bookingReason.visibility = if (hasReason) View.VISIBLE else View.GONE
        if (hasReason) {
            holder.binding.bookingReason.text = "Alasan ditolak: ${booking.rejectionReason}"
        }

        val canApprove = isAdmin && booking.status == "pending"
        val canCancel = (booking.status == "pending" || booking.status == "approved") &&
            (isAdmin || booking.userId == currentUserId)

        holder.binding.btnApprove.visibility = if (canApprove) View.VISIBLE else View.GONE
        holder.binding.btnReject.visibility = if (canApprove) View.VISIBLE else View.GONE
        holder.binding.btnCancelBooking.visibility = if (!canApprove && canCancel) View.VISIBLE else View.GONE
        holder.binding.bookingActions.visibility =
            if (canApprove || canCancel) View.VISIBLE else View.GONE

        holder.binding.btnApprove.setOnClickListener { onApprove(item) }
        holder.binding.btnReject.setOnClickListener { onReject(item) }
        holder.binding.btnCancelBooking.setOnClickListener { onCancel(item) }
    }
}
