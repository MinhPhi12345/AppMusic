package com.example.project.adapter

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.signature.ObjectKey
import com.example.project.R
import com.example.project.model.User
import java.io.File

class AdminUserAdapter(
    private var userList: List<User>,
    private val onRoleClick: (User) -> Unit,   // Đổi tên để rõ ràng hơn
    private val onDeleteClick: (User) -> Unit
) : RecyclerView.Adapter<AdminUserAdapter.UserViewHolder>() {

    private var originalList: List<User> = userList.toList()

    class UserViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivUserAvatar: ImageView = view.findViewById(R.id.ivUserAvatar)
        val tvUsername: TextView = view.findViewById(R.id.tvUsername)
        val tvUserContact: TextView = view.findViewById(R.id.tvUserContact)
        val tvRoleBadge: TextView = view.findViewById(R.id.tvRoleBadge)
        val btnDelete: ImageButton = view.findViewById(R.id.btnDeleteUser)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_admin_user, parent, false)
        return UserViewHolder(view)
    }

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        val user = userList[position]
        holder.tvUsername.text = user.username
        holder.tvUserContact.text = user.email ?: user.phone ?: "Không có thông tin liên lạc"

        // Màu sắc Badge
        holder.tvRoleBadge.text = user.role.uppercase()
        val color = when (user.role.lowercase()) {
            "admin" -> Color.parseColor("#FF5252")
            "artist" -> Color.parseColor("#7C4DFF")
            else -> Color.parseColor("#4CAF50")
        }
        holder.tvRoleBadge.backgroundTintList = ColorStateList.valueOf(color)

        // Load ảnh
        if (!user.avatarPath.isNullOrEmpty()) {
            val file = File(user.avatarPath)
            if (file.exists()) {
                // TẮT TINT (màu tím) để hiện ảnh thật
                holder.ivUserAvatar.imageTintList = null

                Glide.with(holder.itemView.context)
                    .load(file)
                    .signature(ObjectKey(file.lastModified().toString()))
                    .diskCacheStrategy(DiskCacheStrategy.NONE)
                    .skipMemoryCache(true)
                    .placeholder(R.drawable.ic_avatar)
                    .centerCrop()
                    .into(holder.ivUserAvatar)
            } else {
                // BẬT LẠI TINT (màu tím) cho icon mặc định
                holder.ivUserAvatar.imageTintList = ColorStateList.valueOf(Color.parseColor("#7C4DFF"))
                holder.ivUserAvatar.setImageResource(R.drawable.ic_avatar)
            }
        } else {
            // BẬT LẠI TINT (màu tím) cho icon mặc định
            holder.ivUserAvatar.imageTintList = ColorStateList.valueOf(Color.parseColor("#7C4DFF"))
            holder.ivUserAvatar.setImageResource(R.drawable.ic_avatar)
        }

        // CHỈ GẮN CLICK VÀO BADGE ROLE
        holder.tvRoleBadge.setOnClickListener { onRoleClick(user) }

        holder.btnDelete.setOnClickListener { onDeleteClick(user) }
    }

    override fun getItemCount() = userList.size

    fun updateData(newList: List<User>) {
        originalList = newList.toList()
        userList = newList
        notifyDataSetChanged()
    }

    fun filter(query: String) {
        userList = if (query.isBlank()) originalList
        else originalList.filter { it.username.contains(query, true) || (it.email?.contains(query, true) ?: false) }
        notifyDataSetChanged()
    }
}