package com.example.project.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.project.R

class HistoryAdapter(
    private var historyList: List<String>,
    private val onItemClick: (String) -> Unit,
    private val onDeleteClick: (String) -> Unit
) : RecyclerView.Adapter<HistoryAdapter.HistoryViewHolder>() {

    class HistoryViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvKeyword: TextView = view.findViewById(R.id.tvHistoryKeyword)
        val ivDelete: ImageView = view.findViewById(R.id.ivDeleteHistory)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_history, parent, false)
        return HistoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
        val keyword = historyList[position]
        holder.tvKeyword.text = keyword

        // Nhấn vào từ khóa để tìm lại
        holder.itemView.setOnClickListener { onItemClick(keyword) }

        // Nhấn vào nút X để xóa mục này
        holder.ivDelete.setOnClickListener { onDeleteClick(keyword) }
    }

    override fun getItemCount(): Int = historyList.size

    fun updateData(newList: List<String>) {
        this.historyList = newList
        notifyDataSetChanged()
    }
}