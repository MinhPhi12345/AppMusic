package com.example.project.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.project.R
import com.example.project.model.LyricLine

class LyricsAdapter : RecyclerView.Adapter<LyricsAdapter.ViewHolder>() {

    private var lyrics = mutableListOf<LyricLine>()
    private var currentIndex = -1

    // Cập nhật toàn bộ danh sách lời bài hát
    fun setData(newList: List<LyricLine>) {
        this.lyrics = newList.toMutableList()
        this.currentIndex = -1 // Reset khi đổi bài
        notifyDataSetChanged()
    }

    // Hàm quan trọng nhất: Đổi màu dòng đang phát
    fun highlightLine(index: Int) {
        if (index != currentIndex && index < lyrics.size) {
            val oldIndex = currentIndex
            currentIndex = index

            // Chỉ cập nhật 2 dòng thay đổi để app mượt, không bị giật
            notifyItemChanged(oldIndex)
            notifyItemChanged(currentIndex)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_lyric_line, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val line = lyrics[position]
        holder.tvLine.text = line.content

        if (position == currentIndex) {
            // --- DÒNG ĐANG HÁT: VÀNG NHẠT ---
            holder.tvLine.setTextColor(Color.parseColor("#FFF59D")) // Màu Vàng nhạt (Creamy Yellow)
            holder.tvLine.alpha = 1.0f
            holder.tvLine.textSize = 22f // Phóng to lên một chút

            // Hiệu ứng phóng to mượt mà
            holder.tvLine.animate().scaleX(1.1f).scaleY(1.1f).setDuration(200).start()
        } else {
            // --- CÁC DÒNG CÒN LẠI: TRẮNG MỜ ---
            holder.tvLine.setTextColor(Color.WHITE)
            holder.tvLine.alpha = 0.4f // Làm mờ đi để nổi bật dòng chính
            holder.tvLine.textSize = 18f

            // Thu nhỏ về bình thường
            holder.tvLine.animate().scaleX(1.0f).scaleY(1.0f).setDuration(200).start()
        }
    }

    override fun getItemCount() = lyrics.size

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvLine: TextView = view.findViewById(R.id.tvLyricItem)
    }
}