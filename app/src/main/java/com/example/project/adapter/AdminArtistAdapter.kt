package com.example.project.adapter

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.signature.ObjectKey
import com.example.project.R
import com.example.project.model.Artist
import com.google.android.material.imageview.ShapeableImageView
import java.io.File

class AdminArtistAdapter(
    private var list: List<Artist>,
    private val onItemClick: (Artist) -> Unit // CHỈ CÒN SỰ KIỆN NÀY
) : RecyclerView.Adapter<AdminArtistAdapter.ArtistViewHolder>() {

    private var originalList: List<Artist> = list.toList()

    class ArtistViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imgArtist: ShapeableImageView = view.findViewById(R.id.imgArtistThumb)
        val tvName: TextView = view.findViewById(R.id.tvArtistName)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ArtistViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_artist_admin, parent, false)
        return ArtistViewHolder(view)
    }

    override fun onBindViewHolder(holder: ArtistViewHolder, position: Int) {
        val artist = list[position]
        holder.tvName.text = artist.name

        if (!artist.imagePath.isNullOrEmpty()) {
            val imgFile = File(artist.imagePath)
            if (imgFile.exists()) {
                holder.imgArtist.imageTintList = null
                Glide.with(holder.itemView.context)
                    .load(imgFile)
                    .signature(ObjectKey(imgFile.lastModified().toString()))
                    .diskCacheStrategy(DiskCacheStrategy.NONE)
                    .skipMemoryCache(true)
                    .placeholder(R.drawable.ic_music)
                    .centerCrop()
                    .into(holder.imgArtist)
            } else {
                showDefaultIcon(holder)
            }
        } else {
            showDefaultIcon(holder)
        }

        // Bắt sự kiện click vào toàn bộ Item
        holder.itemView.setOnClickListener { onItemClick(artist) }
    }

    override fun getItemCount(): Int = list.size

    private fun showDefaultIcon(holder: ArtistViewHolder) {
        holder.imgArtist.imageTintList = ColorStateList.valueOf(Color.parseColor("#7C4DFF"))
        holder.imgArtist.setImageResource(R.drawable.ic_music)
    }

    fun updateData(newList: List<Artist>) {
        this.originalList = newList.toList()
        this.list = newList
        notifyDataSetChanged()
    }

    fun filter(query: String) {
        list = if (query.isBlank()) {
            originalList
        } else {
            originalList.filter { it.name.contains(query, ignoreCase = true) }
        }
        notifyDataSetChanged()
    }
}