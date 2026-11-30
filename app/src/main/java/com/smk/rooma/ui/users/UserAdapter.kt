package com.smk.rooma.ui.users

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.smk.rooma.data.User
import com.smk.rooma.databinding.ItemUserBinding
import com.smk.rooma.util.Formats

class UserAdapter(
    private val onClick: (User) -> Unit
) : ListAdapter<User, UserAdapter.VH>(DIFF) {

    private var classNames: Map<Long, String> = emptyMap()

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<User>() {
            override fun areItemsTheSame(a: User, b: User) = a.id == b.id
            override fun areContentsTheSame(a: User, b: User) = a == b
        }
    }

    fun setClassNames(map: Map<Long, String>) {
        classNames = map
        notifyDataSetChanged()
    }

    inner class VH(val binding: ItemUserBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemUserBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val user = getItem(position)
        holder.binding.userInitials.text = Formats.initials(user.name)
        holder.binding.userName.text = user.name
        holder.binding.userEmail.text = user.email
        holder.binding.userRole.text = Formats.roleLabel(user.role)

        val extra = when (user.role) {
            "student" -> classNames[user.classId] ?: "-"
            "teacher" -> user.subjectFocus.ifBlank { "Guru" }
            else -> "-"
        }
        holder.binding.userMeta.text = "${user.identifier.ifBlank { "-" }} • $extra"

        holder.binding.userActive.text = if (user.isActive) "Aktif" else "Nonaktif"
        holder.binding.userActive.setBackgroundResource(
            if (user.isActive) com.smk.rooma.R.drawable.bg_badge_green else com.smk.rooma.R.drawable.bg_badge_gray
        )
        holder.binding.userActive.setTextColor(
            holder.binding.root.context.getColor(
                if (user.isActive) com.smk.rooma.R.color.rooma_green else com.smk.rooma.R.color.rooma_gray_text
            )
        )

        holder.binding.root.setOnClickListener { onClick(user) }
    }
}
