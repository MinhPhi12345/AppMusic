package com.example.project.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.project.R
import com.example.project.model.Artist
import com.google.android.material.imageview.ShapeableImageView
import java.io.File

class AdminArtistAdapter(
    private var list: List<Artist>,
    private val onEditClick: (Artist) -> Unit,
    private val onDeleteClick: (Artist) -> Unit
) : RecyclerView.Adapter<AdminArtistAdapter.ArtistViewHolder>() {

    class ArtistViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imgArtist: ShapeableImageView = view.findViewById(R.id.imgArtistThumb)
        val tvName: TextView = view.findViewById(R.id.tvArtistName)
        val btnEdit: ImageButton = view.findViewById(R.id.btnEditArtist)
        val btnDelete: ImageButton = view.findViewById(R.id.btnDeleteArtist)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ArtistViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_artist_admin, parent, false)
        return ArtistViewHolder(view)
    }

    override fun onBindViewHolder(holder: ArtistViewHolder, position: Int) {
        val artist = list[position]
        holder.tvName.text = artist.name

        // Hiển thị ảnh nghệ sĩ từ imagePath (String)
        if (!artist.imagePath.isNullOrEmpty()) {
            val imgFile = File(artist.imagePath)
            if (imgFile.exists()) {
                Glide.with(holder.itemView.context)
                    .load(imgFile)
                    .placeholder(R.drawable.ic_music)
                    .into(holder.imgArtist)
            }
        } else {
            holder.imgArtist.setImageResource(R.drawable.ic_music)
        }

        // Sự kiện nút Sửa
        holder.btnEdit.setOnClickListener { onEditClick(artist) }

        // Sự kiện nút Xóa
        holder.btnDelete.setOnClickListener { onDeleteClick(artist) }
    }

    override fun getItemCount(): Int = list.size

    // Hàm cập nhật danh sách khi có thay đổi
    fun updateData(newList: List<Artist>) {
        this.list = newList
        notifyDataSetChanged()
    }
}