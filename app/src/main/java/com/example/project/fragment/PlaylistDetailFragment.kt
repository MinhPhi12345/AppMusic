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

    fun openPlaylistDetail(playlist: Playlist) {
        val fragment = PlaylistDetailFragment()
        val bundle = Bundle()

        // Truyền ID và Tên
        bundle.putLong("playlist_id", playlist.id)
        bundle.putString("playlist_name", playlist.name)
        bundle.putString("playlist_cover_path", playlist.coverPath)

        bundle.putBoolean("is_user_playlist", playlist.type == SongDatabaseHelper.TYPE_USER)
        // ĐÂY LÀ CHỖ PHÂN LOẠI:
        // Nếu playlist.type == 1 (Admin/Gợi ý) -> is_user_playlist = false
        // Nếu playlist.type == 0 (User tạo) -> is_user_playlist = true
        val isUser = playlist.type == SongDatabaseHelper.TYPE_USER
        bundle.putBoolean("is_user_playlist", isUser)

        fragment.arguments = bundle

        // Thực hiện chuyển Fragment
        parentFragmentManager.beginTransaction()
            .setCustomAnimations(R.anim.slide_in_right, R.anim.fade_out, R.anim.fade_in, R.anim.slide_out_right)
            .replace(R.id.fragment_container, fragment)
            .addToBackStack(null)
            .commit()
    }

    private fun setupRecyclerView() {
        songAdapter = SongAdapter(
            showNumber = true,
            onSongClick = { song ->
                val mainActivity = requireActivity() as? com.example.project.activity.MainActivity
                mainActivity?.playSong(song)

                // (Tùy chọn) Hiện thông báo cho vui mắt
                Toast.makeText(requireContext(), "Đang phát: ${song.title}", Toast.LENGTH_SHORT).show()
            },
            onMoreClick = { song, view ->
                // TODO: Hiện PopupMenu (Xóa khỏi playlist,...)
            }
        )

        rcvSongs.apply {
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

            // 1. Load ảnh chính (Có bo góc 24px)
            com.bumptech.glide.Glide.with(this)
                .load(coverPath)
                .centerCrop()
                .transform(com.bumptech.glide.load.resource.bitmap.RoundedCorners(24))
                .placeholder(R.drawable.ic_music)
                .error(R.drawable.ic_music)
                .into(imgCover)

            // Load vào ảnh nền mờ
            com.bumptech.glide.Glide.with(this)
                .load(coverPath)
                .apply(com.bumptech.glide.request.RequestOptions.bitmapTransform(BlurTransformation(25, 3)))
                .placeholder(R.drawable.ic_music)
                .error(R.drawable.ic_music)
                .into(imgBackground)

            // 3. Load trạng thái Favorite
            if (!isUserPlaylist) {
                isFavorite = dbHelper.isPlaylistFavorite(playlistId)
                updateFavoriteIcon()
            }
        }
    }

    private fun loadSongsFromDatabase() {
        if (playlistId == -1L) return

        // Lấy danh sách bài hát dựa trên playlistId từ bảng trung gian
        val songs = dbHelper.getSongsInPlaylist(playlistId)
        songAdapter.submitList(songs)

        txtSubtitle.text = "${songs.size} bài hát"
    }

    private fun setupActions() {
        // Nút quay lại
        btnBack.setOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }

        // Phát tất cả
        btnPlayAll.setOnClickListener {
            val songs = songAdapter.currentList
            if (songs.isNotEmpty()) {
                // TODO: Logic phát toàn bộ list
            }
        }

        // Cập nhật icon ban đầu cho nút Action
        updateActionButton()

        btnAction.setOnClickListener {
            if (isUserPlaylist) {
                // LÀ PLAYLIST CỦA TÔI -> Mở màn hình thêm bài
                openAddSongScreen()
            } else {
                // LÀ PLAYLIST GỢI Ý -> Nhấn tim để yêu thích
                isFavorite = !isFavorite
                updateFavoriteIcon()

                // Lưu trạng thái yêu thích vào DB
                dbHelper.toggleFavoritePlaylist(playlistId, isFavorite)
            }
        }
    }

    private fun updateActionButton() {
        if (isUserPlaylist) {
            btnAction.setImageResource(R.drawable.ic_add) // Icon dấu cộng
        } else {
            updateFavoriteIcon() // Icon trái tim
        }
    }

    private fun updateFavoriteIcon() {
        if (isFavorite) {
            btnAction.setImageResource(R.drawable.ic_favorite) // Tim đầy
        } else {
            btnAction.setImageResource(R.drawable.ic_favorite_border) // Tim rỗng
        }
    }

    fun updatePlayingSong(songId: Long) {
        if (::songAdapter.isInitialized) {
            songAdapter.setPlayingSongId(songId)
        }
    }

    private fun openAddSongScreen() {
        // Mở cái Dialog quản lý mà bạn đã làm
        val playlistName = txtTitle.text.toString()
        val manageDialog = ManagePlaylistSongsDialog(playlistId, playlistName) {
            // Sau khi Admin/User thêm bài trong Dialog, load lại list ở đây để cập nhật UI
            loadSongsFromDatabase()
        }
        manageDialog.show(childFragmentManager, "ManageSongs")
    }
}