package com.example.project.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.core.graphics.toColorInt
import androidx.recyclerview.widget.RecyclerView
import com.example.project.R

class GenreAdapter(private val genres: List<String>, private val onGenreClick: (String) -> Unit) :
    RecyclerView.Adapter<GenreAdapter.GenreViewHolder>() {

    class GenreViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvGenreName: TextView = itemView.findViewById(R.id.tvGenreName)
        val rlGenre: RelativeLayout = itemView.findViewById(R.id.rlGenre)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GenreViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_genre, parent, false)
        return GenreViewHolder(view)
    }

    override fun onBindViewHolder(holder: GenreViewHolder, position: Int) {
        val genre = genres[position]
        holder.tvGenreName.text = genre
        holder.itemView.setOnClickListener { onGenreClick(genre) }

        // Bảng màu Pastel Modern: Nhẹ nhàng, không chói, phù hợp cả sáng/tối
        val colors = listOf(
            "#FF8A80", // Hồng san hô
            "#81D4FA", // Xanh dương nhạt
            "#A5D6A7", // Xanh lá pastel
            "#CE93D8", // Tím nhẹ
            "#FFCC80", // Cam nhạt
            "#80CBC4", // Xanh ngọc
            "#9FA8DA", // Xanh indigo nhạt
            "#BCAAA4", // Nâu xám nhẹ
            "#F48FB1", // Hồng phấn
            "#90CAF9", // Xanh blue
            "#C5E1A5", // Xanh cốm nhạt
            "#FFE082"  // Vàng hổ phách nhạt
        )
        val colorString = colors[position % colors.size]
        holder.rlGenre.setBackgroundColor(colorString.toColorInt())
    }

    override fun getItemCount(): Int = genres.size
}