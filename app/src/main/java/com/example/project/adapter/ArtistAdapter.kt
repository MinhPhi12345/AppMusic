package com.example.project.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.project.R
import com.example.project.model.Artist
import com.google.android.material.imageview.ShapeableImageView

class ArtistAdapter(
    private var artistList: MutableList<Artist>,
    private val onArtistClick: (Artist) -> Unit // THÊM: Sự kiện click
) : RecyclerView.Adapter<ArtistAdapter.ArtistViewHolder>() {

    class ArtistViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imgArtist: ShapeableImageView = view.findViewById(R.id.imgArtist)
        val txtArtistName: TextView = view.findViewById(R.id.txtArtistName)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ArtistViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_artist, parent, false)
        return ArtistViewHolder(view)
    }

    override fun onBindViewHolder(holder: ArtistViewHolder, position: Int) {
        val artist = artistList[position]
        holder.txtArtistName.text = artist.name

        // Load ảnh nghệ sĩ
        Glide.with(holder.itemView.context)
            .load(artist.imagePath)
            .placeholder(R.drawable.ic_music)
            .error(R.drawable.ic_music)
            .centerCrop()
            .into(holder.imgArtist)

        // Xử lý sự kiện nhấn vào nghệ sĩ
        holder.itemView.setOnClickListener {
            onArtistClick(artist)
        }
    }

    fun updateList(newList: List<Artist>) {
        artistList.clear()
        artistList.addAll(newList)
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = artistList.size
}