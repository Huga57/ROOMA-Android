package com.smk.rooma.ui.rooms

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.smk.rooma.R
import com.smk.rooma.data.RoomWithUsage
import com.smk.rooma.databinding.ItemRoomBinding
import com.smk.rooma.ui.styleBadge
import com.smk.rooma.util.Formats

class RoomAdapter(
    private val onBook: (RoomWithUsage) -> Unit,
    private val onEdit: (RoomWithUsage) -> Unit,
    private val onDelete: (RoomWithUsage) -> Unit
) : ListAdapter<RoomWithUsage, RoomAdapter.VH>(DIFF) {

    var canManage: Boolean = false
    var canBook: Boolean = false

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<RoomWithUsage>() {
            override fun areItemsTheSame(a: RoomWithUsage, b: RoomWithUsage) = a.room.id == b.room.id
            override fun areContentsTheSame(a: RoomWithUsage, b: RoomWithUsage) = a == b
        }
    }

    inner class VH(val binding: ItemRoomBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemRoomBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        val room = item.room
        val context = holder.binding.root.context

        holder.binding.roomName.text = room.name
        holder.binding.roomMeta.text =
            "${room.code} • ${room.building} • ${room.floor} • ${room.capacity} orang"
        holder.binding.roomFacilities.text = if (item.facilitiesList.isEmpty()) {
            "Belum ada fasilitas"
        } else {
            item.facilitiesList.joinToString(" • ")
        }

        styleBadge(holder.binding.roomStatus, item.liveStatus)

        holder.binding.roomIcon.setBackgroundResource(
            when (item.liveStatus) {
                "available" -> R.drawable.bg_icon_green
                "occupied" -> R.drawable.bg_icon_amber
                else -> R.drawable.bg_icon_red
            }
        )
        holder.binding.roomIcon.setColorFilter(
            ContextCompat.getColor(
                context,
                when (item.liveStatus) {
                    "available" -> R.color.rooma_green
                    "occupied" -> R.color.rooma_amber
                    else -> R.color.rooma_red
                }
            )
        )

        holder.binding.btnBook.visibility = if (canBook && room.status == "available") View.VISIBLE else View.GONE
        holder.binding.btnEditRoom.visibility = if (canManage) View.VISIBLE else View.GONE
        holder.binding.btnDeleteRoom.visibility = if (canManage) View.VISIBLE else View.GONE
        holder.binding.roomActions.visibility =
            if (canManage || (canBook && room.status == "available")) View.VISIBLE else View.GONE

        holder.binding.btnBook.setOnClickListener { onBook(item) }
        holder.binding.btnEditRoom.setOnClickListener { onEdit(item) }
        holder.binding.btnDeleteRoom.setOnClickListener { onDelete(item) }
    }
}
