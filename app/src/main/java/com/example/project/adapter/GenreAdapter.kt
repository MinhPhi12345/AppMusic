package com.example.project.adapter

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RelativeLayout
import android.widget.TextView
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

        val gradientPairs = listOf(
            Pair("#FF5F6D", "#FFC371"), // Đỏ cam rực rỡ
            Pair("#2193b0", "#6dd5ed"), // Xanh biển sâu
            Pair("#70e1f5", "#ffd194"), // Xanh trời - vàng
            Pair("#00c6ff", "#0072ff"), // Xanh dương gradient
            Pair("#f953c6", "#b91d73"), // Hồng tím đậm
            Pair("#0575E6", "#021B79"), // Xanh Navy đậm
            Pair("#833ab4", "#fd1d1d"), // Tím chuyển đỏ (Instagram vibe)
            Pair("#11998e", "#38ef7d"), // Xanh lá ngọc
            Pair("#fc4a1a", "#f7b733"), // Cam cháy rực
            Pair("#8e44ad", "#c0392b"), // Tím đỏ rượu
            Pair("#12c2e9", "#f64f59"), // Xanh - hồng (Modern)
            Pair("#3a1c71", "#ffaf7b")  // Tím đậm chuyển cam
        )

        val colors = gradientPairs[position % gradientPairs.size]

        val gradientDrawable = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(
                Color.parseColor(colors.first),
                Color.parseColor(colors.second)
            )
        )
        gradientDrawable.cornerRadius = 0f 
        
        holder.rlGenre.background = gradientDrawable
    }

    override fun getItemCount(): Int = genres.size
}