package com.example.project.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.project.R
import com.example.project.model.User

class AdminUserAdapter(
    private var userList: List<User>,
    private val onDeleteClick: (User) -> Unit
) : RecyclerView.Adapter<AdminUserAdapter.UserViewHolder>() {

    private var originalList: List<User> = userList.toList()

    class UserViewHolder(view: View) : RecyclerView.ViewHolder(view) {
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

        // Thiết lập nhãn Role và màu sắc
        holder.tvRoleBadge.text = user.role.uppercase()
        when (user.role.lowercase()) {
            "admin" -> holder.tvRoleBadge.setBackgroundColor(Color.parseColor("#FF5252")) // Đỏ
            "artist" -> holder.tvRoleBadge.setBackgroundColor(Color.parseColor("#7C4DFF")) // Tím đậm
            else -> holder.tvRoleBadge.setBackgroundColor(Color.parseColor("#4CAF50")) // Xanh lá (User)
        }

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