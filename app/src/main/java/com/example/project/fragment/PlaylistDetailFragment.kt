package com.example.project.fragment

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.PopupMenu
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.bumptech.glide.request.RequestOptions
import jp.wasabeef.glide.transformations.BlurTransformation
import com.example.project.R
import com.example.project.adapter.SongAdapter
import com.example.project.database.SongDatabaseHelper
import com.example.project.dialog.ManagePlaylistSongsDialog
import com.example.project.model.Song
import com.google.android.material.bottomsheet.BottomSheetDialog

class PlaylistDetailFragment : Fragment(R.layout.fragment_playlist_detail) {

    private lateinit var btnBack: ImageButton
    private lateinit var btnPlaylistOption: ImageButton
    private lateinit var btnPlayAll: LinearLayout
    private lateinit var btnAction: ImageButton
    private lateinit var imgCover: ImageView
    private lateinit var imgBackground: ImageView
    private lateinit var txtTitle: TextView
    private lateinit var txtSubtitle: TextView
    private lateinit var rcvSongs: RecyclerView

    private lateinit var songAdapter: SongAdapter
    private lateinit var dbHelper: SongDatabaseHelper

    private var playlistId: Long = -1L
    private var isUserPlaylist: Boolean = true
    private var isFavorite: Boolean = false
    private var isAlbum: Boolean = false

    // ĐÃ THÊM: Biến kiểm tra xem có phải Artist đang mở từ Studio không
    private var isManageMode: Boolean = false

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
        btnPlaylistOption = view.findViewById(R.id.btnPlaylistOption)
        btnPlayAll = view.findViewById(R.id.btnPlayAll)
        btnAction = view.findViewById(R.id.btnAction)
        imgCover = view.findViewById(R.id.imgPlaylist)
        imgBackground = view.findViewById(R.id.imgBackground)
        txtTitle = view.findViewById(R.id.txtTitle)
        txtSubtitle = view.findViewById(R.id.txtSubtitle)
        rcvSongs = view.findViewById(R.id.rcvSongs)
    }

    private fun setupRecyclerView() {
        songAdapter = SongAdapter(
            showNumber = true,
            isPlaylistView = true,
            onSongClick = { song ->
                val currentSongs = songAdapter.currentList
                val mainApp = com.example.project.activity.MainActivity.instance
                if (mainApp != null) {
                    mainApp.playSong(song, currentSongs)
                    Toast.makeText(requireContext(), "Đang phát: ${song.title}", Toast.LENGTH_SHORT).show()
                }
            },
            onMoreClick = { song, _ ->
                showSongOptions(song)
            }
        )

        rcvSongs.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = songAdapter
        }
    }

    private fun setupActions() {
        btnBack.setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        btnPlaylistOption.setOnClickListener { view ->
            showPlaylistMenu(view)
        }

        btnPlayAll.setOnClickListener {
            val songs = songAdapter.currentList
            if (songs.isNotEmpty()) {
                val mainActivity = requireActivity() as? com.example.project.activity.MainActivity
                mainActivity?.playSong(songs[0], songs)
            }
        }

        updateActionButton()

        btnAction.setOnClickListener {
            // ĐÃ SỬA: Nếu là Playlist của User HOẶC đang ở chế độ Quản lý Studio -> Mở thêm bài
            if ((isUserPlaylist && !isAlbum) || isManageMode) {
                openAddSongScreen()
            } else {
                // Ngược lại (User xem Album/Playlist gợi ý) -> Chức năng thả tim
                isFavorite = !isFavorite

                if (isAlbum) {
                    dbHelper.toggleFavoriteAlbum(playlistId, isFavorite)
                    val msg = if (isFavorite) "Đã thêm Album vào yêu thích" else "Đã xóa Album khỏi yêu thích"
                    Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                } else {
                    dbHelper.toggleFavoritePlaylist(playlistId, isFavorite)
                    val msg = if (isFavorite) "Đã thêm Playlist vào yêu thích" else "Đã xóa Playlist khỏi yêu thích"
                    Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                }

                updateFavoriteIcon()
            }
        }
    }

    private fun showPlaylistMenu(anchor: View) {
        val popup = PopupMenu(requireContext(), anchor)
        popup.menuInflater.inflate(R.menu.menu_playlist_detail, popup.menu)

        // ĐÃ SỬA: Cho phép sửa tên/xóa nếu là Playlist của user HOẶC ở chế độ ManageMode
        val canEdit = (isUserPlaylist && !isAlbum) || isManageMode
        popup.menu.findItem(R.id.opt_edit_name)?.isVisible = canEdit
        popup.menu.findItem(R.id.opt_delete_playlist)?.isVisible = canEdit

        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.opt_edit_name -> {
                    showEditNameDialog()
                    true
                }
                R.id.opt_delete_playlist -> {
                    showConfirmDeleteDialog()
                    true
                }
                else -> false
            }
        }
        popup.show()
    }

    private fun showEditNameDialog() {
        val builder = AlertDialog.Builder(requireContext())
        builder.setTitle(if (isAlbum) "Đổi tên Album" else "Đổi tên danh sách")

        val input = EditText(requireContext())
        input.setText(txtTitle.text.toString())
        input.setPadding(50, 40, 50, 40)
        builder.setView(input)

        builder.setPositiveButton("Lưu") { _, _ ->
            val newName = input.text.toString().trim()
            if (newName.isNotEmpty()) {
                if (isAlbum) {
                    dbHelper.updateAlbum(playlistId, newName)
                } else {
                    dbHelper.updatePlaylistName(playlistId, newName)
                }
                txtTitle.text = newName
                Toast.makeText(requireContext(), "Đã đổi tên thành công!", Toast.LENGTH_SHORT).show()
            }
        }
        builder.setNegativeButton("Hủy", null)
        builder.show()
    }

    private fun showConfirmDeleteDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle(if (isAlbum) "Xóa Album" else "Xóa danh sách")
            .setMessage("Bạn có chắc chắn muốn xóa không?")
            .setPositiveButton("Xóa") { _, _ ->
                val success = if (isAlbum) dbHelper.deleteAlbumOnly(playlistId) else dbHelper.deletePlaylist(playlistId)
                if (success) {
                    Toast.makeText(requireContext(), "Đã xóa thành công!", Toast.LENGTH_SHORT).show()
                    requireActivity().onBackPressedDispatcher.onBackPressed()
                }
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun showSongOptions(song: Song) {
        val dialog = BottomSheetDialog(requireContext())
        val view = layoutInflater.inflate(R.layout.layout_song_options_bottom_sheet, null)

        val imgSongDetail = view.findViewById<ImageView>(R.id.imgSongDetail)
        val tvSongNameDetail = view.findViewById<TextView>(R.id.tvSongNameDetail)
        val tvArtistDetail = view.findViewById<TextView>(R.id.tvArtistDetail)
        val btnRemove = view.findViewById<LinearLayout>(R.id.btnRemoveFromPlaylist)
        val tvActionName = view.findViewById<TextView>(R.id.tvActionName)

        // ĐÃ SỬA: Hiện nút xóa bài hát nếu là Playlist của user HOẶC ở chế độ Quản lý Studio
        btnRemove.visibility = if ((isUserPlaylist && !isAlbum) || isManageMode) View.VISIBLE else View.GONE
        tvActionName?.text = if (isAlbum) "Xóa khỏi Album này" else "Xóa khỏi Playlist này"

        tvSongNameDetail.text = song.title
        tvArtistDetail.text = song.artist

        Glide.with(this).load(song.coverPath).placeholder(R.drawable.ic_music).into(imgSongDetail)

        btnRemove.setOnClickListener {
            if (isAlbum) {
                // Xóa khỏi album (set album_id về -1)
                dbHelper.updateSong(id = song.id, albumId = -1L)
            } else {
                dbHelper.removeSongFromPlaylist(playlistId, song.id)
            }
            loadSongsFromDatabase()
            dialog.dismiss()
            Toast.makeText(requireContext(), "Đã xóa bài hát", Toast.LENGTH_SHORT).show()
        }

        dialog.setContentView(view)
        dialog.show()
    }

    private fun getArgumentsData() {
        arguments?.let {
            playlistId = it.getLong("playlist_id", -1L)
            isUserPlaylist = it.getBoolean("is_user_playlist", true)
            isAlbum = it.getBoolean("is_album", false)
            isManageMode = it.getBoolean("is_manage_mode", false) // ĐỌC CỜ TỪ BƯỚC 1

            txtTitle.text = it.getString("playlist_name", "Danh sách")
            val coverPath = it.getString("playlist_cover_path")

            Glide.with(this)
                .load(coverPath)
                .centerCrop()
                .transform(RoundedCorners(24))
                .placeholder(R.drawable.ic_music)
                .error(R.drawable.ic_music)
                .into(imgCover)

            Glide.with(this)
                .load(coverPath)
                .apply(RequestOptions.bitmapTransform(BlurTransformation(25, 3)))
                .placeholder(R.drawable.ic_music)
                .error(R.drawable.ic_music)
                .into(imgBackground)

            // Lấy trạng thái thả tim (Chỉ cần nếu KHÔNG ở chế độ quản lý)
            if (!isManageMode) {
                if (isAlbum) {
                    isFavorite = dbHelper.isAlbumFavorite(playlistId)
                } else if (!isUserPlaylist) {
                    isFavorite = dbHelper.isPlaylistFavorite(playlistId)
                }
            }

            // ĐÃ SỬA: Hiện dấu 3 chấm nếu là Playlist User HOẶC ở chế độ Quản lý
            btnPlaylistOption.visibility = if ((isUserPlaylist && !isAlbum) || isManageMode) View.VISIBLE else View.GONE
        }
    }

    private fun loadSongsFromDatabase() {
        if (playlistId == -1L) return

        val songs = if (isAlbum) {
            dbHelper.getSongsByAlbum(playlistId)
        } else {
            dbHelper.getSongsInPlaylist(playlistId)
        }

        songAdapter.submitList(songs)

        if (songs.isEmpty()) {
            txtSubtitle.text = "Chưa có bài hát nào"
        } else {
            txtSubtitle.text = "${songs.size} bài hát"
        }
    }

    private fun updateActionButton() {
        // ĐÃ SỬA: Hiện nút Cộng [+] nếu là Playlist User HOẶC ở chế độ Quản lý
        if ((isUserPlaylist && !isAlbum) || isManageMode) {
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
        val manageDialog = ManagePlaylistSongsDialog(playlistId, playlistName, isAlbum) {
            loadSongsFromDatabase()
        }
        manageDialog.show(childFragmentManager, "ManageSongs")
    }
}