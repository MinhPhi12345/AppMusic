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

        // Bảng màu rực rỡ cho thể loại
        val colors = listOf(
            "#E91E63", "#9C27B0", "#673AB7", "#3F51B5", 
            "#2196F3", "#00BCD4", "#009688", "#4CAF50",
            "#8BC34A", "#CDDC39", "#FFEB3B", "#FFC107",
            "#FF9800", "#FF5722", "#795548", "#9E9E9E"
        )
        val colorString = colors[position % colors.size]
        holder.rlGenre.setBackgroundColor(colorString.toColorInt())
    }

    override fun getItemCount(): Int = genres.size
}