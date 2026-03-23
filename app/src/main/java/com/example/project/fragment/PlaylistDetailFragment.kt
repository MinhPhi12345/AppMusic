package com.example.project.ui

import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import jp.wasabeef.glide.transformations.BlurTransformation
import com.example.project.R
import com.example.project.adapter.SongAdapter
import com.example.project.database.SongDatabaseHelper
import com.example.project.dialog.ManagePlaylistSongsDialog
import com.example.project.model.Playlist

class PlaylistDetailFragment : Fragment(R.layout.fragment_playlist_detail) {

    private lateinit var btnBack: ImageButton
    private lateinit var btnPlayAll: LinearLayout
    private lateinit var btnAction: ImageButton
    private lateinit var imgCover: android.widget.ImageView
    private lateinit var imgBackground: ImageView

    private lateinit var txtTitle: TextView
    private lateinit var txtSubtitle: TextView
    private lateinit var rcvSongs: RecyclerView

    private lateinit var songAdapter: SongAdapter
    private lateinit var dbHelper: SongDatabaseHelper

    private var playlistId: Long = -1L
    private var isUserPlaylist: Boolean = true
    private var isFavorite: Boolean = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = SongDatabaseHelper(requireContext())

        initViews(view)
        setupRecyclerView()
        getArgumentsData()
        loadSongsFromDatabase()
        setupActions()
    }

    private fun initViews(view: View) {
        btnBack = view.findViewById(R.id.btnBack)
        btnPlayAll = view.findViewById(R.id.btnPlayAll)
        btnAction = view.findViewById(R.id.btnAction)
        imgCover = view.findViewById(R.id.imgPlaylist)
        imgBackground = view.findViewById(R.id.imgBackground)
        txtTitle = view.findViewById(R.id.txtTitle)
        txtSubtitle = view.findViewById(R.id.txtSubtitle)
        rcvSongs = view.findViewById(R.id.rcvSongs)
    }

    // --- PHẦN SỬA ĐỔI QUAN TRỌNG NHẤT Ở ĐÂY ---
    private fun setupRecyclerView() {
        songAdapter = SongAdapter(
            showNumber = true,
            isPlaylistView = true, // THÊM DÒNG NÀY: Để kích hoạt giao diện ảnh bên trái
            onSongClick = { song ->
                val mainActivity = requireActivity() as? com.example.project.activity.MainActivity
                mainActivity?.playSong(song)
                Toast.makeText(requireContext(), "Đang phát: ${song.title}", Toast.LENGTH_SHORT).show()
            },
            onMoreClick = { song, view ->
                // TODO: Hiện PopupMenu
            }
        )

        rcvSongs.apply {
            // Đảm bảo dùng LinearLayoutManager để xếp hàng dọc
            layoutManager = LinearLayoutManager(requireContext())
            adapter = songAdapter
        }
    }

    private fun getArgumentsData() {
        arguments?.let {
            playlistId = it.getLong("playlist_id", -1L)
            isUserPlaylist = it.getBoolean("is_user_playlist", true)
            txtTitle.text = it.getString("playlist_name", "Playlist")
            val coverPath = it.getString("playlist_cover_path")

            android.util.Log.d("DEBUG_IMAGE", "Đường dẫn ảnh nhận được: $coverPath")

            com.bumptech.glide.Glide.with(this)
                .load(coverPath)
                .centerCrop()
                .transform(com.bumptech.glide.load.resource.bitmap.RoundedCorners(24))
                .placeholder(R.drawable.ic_music)
                .error(R.drawable.ic_music)
                .into(imgCover)

            com.bumptech.glide.Glide.with(this)
                .load(coverPath)
                .apply(com.bumptech.glide.request.RequestOptions.bitmapTransform(BlurTransformation(25, 3)))
                .placeholder(R.drawable.ic_music)
                .error(R.drawable.ic_music)
                .into(imgBackground)

            if (!isUserPlaylist) {
                isFavorite = dbHelper.isPlaylistFavorite(playlistId)
                updateFavoriteIcon()
            }
        }
    }

    private fun loadSongsFromDatabase() {
        if (playlistId == -1L) return
        val songs = dbHelper.getSongsInPlaylist(playlistId)
        songAdapter.submitList(songs)
        txtSubtitle.text = "${songs.size} bài hát"
    }

    private fun setupActions() {
        btnBack.setOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }

        btnPlayAll.setOnClickListener {
            val songs = songAdapter.currentList
            if (songs.isNotEmpty()) {
                // Logic phát toàn bộ
            }
        }

        updateActionButton()

        btnAction.setOnClickListener {
            if (isUserPlaylist) {
                openAddSongScreen()
            } else {
                isFavorite = !isFavorite
                updateFavoriteIcon()
                dbHelper.toggleFavoritePlaylist(playlistId, isFavorite)
            }
        }
    }

    private fun updateActionButton() {
        if (isUserPlaylist) {
            btnAction.setImageResource(R.drawable.ic_add)
        } else {
            updateFavoriteIcon()
        }
    }

    private fun updateFavoriteIcon() {
        if (isFavorite) {
            btnAction.setImageResource(R.drawable.ic_favorite)
        } else {
            btnAction.setImageResource(R.drawable.ic_favorite_border)
        }
    }

    fun updatePlayingSong(songId: Long) {
        if (::songAdapter.isInitialized) {
            songAdapter.setPlayingSongId(songId)
        }
    }

    private fun openAddSongScreen() {
        val playlistName = txtTitle.text.toString()
        val manageDialog = ManagePlaylistSongsDialog(playlistId, playlistName) {
            loadSongsFromDatabase()
        }
        manageDialog.show(childFragmentManager, "ManageSongs")
    }
}