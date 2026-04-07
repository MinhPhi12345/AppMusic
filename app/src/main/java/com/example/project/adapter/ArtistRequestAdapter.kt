package com.example.project.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.project.R
import com.example.project.model.ArtistRequest
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ArtistRequestAdapter(
    private var requestList: List<ArtistRequest>,
    private val onApproveClick: (ArtistRequest) -> Unit,
    private val onRejectClick: (ArtistRequest) -> Unit
) : RecyclerView.Adapter<ArtistRequestAdapter.RequestViewHolder>() {

    // Danh sách gốc dùng để so sánh khi tìm kiếm
    private var originalList: List<ArtistRequest> = requestList.toList()

    class RequestViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvUsername: TextView = itemView.findViewById(R.id.tvUsername)
        val tvDate: TextView = itemView.findViewById(R.id.tvDate)
        val tvSocialLink: TextView = itemView.findViewById(R.id.tvSocialLink)
        val btnApprove: MaterialButton = itemView.findViewById(R.id.btnApprove)
        val btnReject: MaterialButton = itemView.findViewById(R.id.btnReject)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RequestViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_artist_request, parent, false)
        return RequestViewHolder(view)
    }

    override fun onBindViewHolder(holder: RequestViewHolder, position: Int) {
        val request = requestList[position]

        // Đổ dữ liệu lên UI
        holder.tvUsername.text = request.username
        holder.tvSocialLink.text = "Link: ${request.socialLink}"

        try {
            val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
            val date = Date(request.requestDate.toLong())
            holder.tvDate.text = "Ngày gửi: ${sdf.format(date)}"
        } catch (e: Exception) {
            holder.tvDate.text = "Ngày gửi: Không rõ"
        }

        holder.btnApprove.setOnClickListener { onApproveClick(request) }
        holder.btnReject.setOnClickListener { onRejectClick(request) }
    }

    override fun getItemCount(): Int {
        return requestList.size
    }

    fun updateData(newList: List<ArtistRequest>) {
        originalList = newList.toList() // Phải cập nhật cả list gốc
        requestList = newList
        notifyDataSetChanged()
    }

    // Hàm tìm kiếm theo tên User
    fun filter(query: String) {
        requestList = if (query.isBlank()) {
            originalList
        } else {
            originalList.filter {
                it.username.contains(query, ignoreCase = true)
            }
        }
        notifyDataSetChanged()
    }
}