package com.example.project.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.graphics.toColorInt
import androidx.recyclerview.widget.RecyclerView
import com.example.project.R

class GenreAdapter(private val genres: List<String>, private val onGenreClick: (String) -> Unit) :
    RecyclerView.Adapter<GenreAdapter.GenreViewHolder>() {

    class GenreViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvGenreName: TextView = itemView.findViewById(R.id.tvGenreName)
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

        val colors = listOf("#3F51B5", "#E91E63", "#4CAF50", "#FF9800", "#9C27B0", "#00BCD4")
        val colorString = colors[position % colors.size]
        holder.tvGenreName.setBackgroundColor(colorString.toColorInt())
    }

    override fun getItemCount(): Int = genres.size
}