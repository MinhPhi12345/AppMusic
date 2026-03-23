package com.example.project.dialog

import android.app.Dialog
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.project.R
import com.example.project.adapter.AddSongToPlaylistAdapter
import com.example.project.adapter.PlaylistSongAdapter
import com.example.project.database.SongDatabaseHelper
import com.example.project.model.Song

class ManagePlaylistSongsDialog(
    private val playlistId: Long,
    private val playlistName: String,
    private val onDataChanged: (() -> Unit)? = null
) : DialogFragment() {

    private lateinit var db: SongDatabaseHelper
    private lateinit var tvTitle: TextView
    private lateinit var tvSongCount: TextView
    private lateinit var etSearchSong: EditText
    private lateinit var recyclerPlaylistSongs: RecyclerView
    private lateinit var recyclerAllSongs: RecyclerView

    private lateinit var playlistSongAdapter: PlaylistSongAdapter
    private lateinit var addSongAdapter: AddSongToPlaylistAdapter

    private var availableSongs: List<Song> = emptyList()

    // SỬA ĐỔI: Sử dụng onCreateDialog đúng cách
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val inflater = LayoutInflater.from(requireContext())
        val view = inflater.inflate(R.layout.dialog_manage_playlist_song, null)

        db = SongDatabaseHelper(requireContext())

        // Phải truyền 'view' vào initViews để tìm ID bên trong nó
        initViews(view)
        setupAdapters()
        loadDataSafe()
        setupSearch()

        // Gán sự kiện nút đóng ngay tại đây
        view.findViewById<ImageButton>(R.id.btnClose)?.setOnClickListener {
            dismiss()
        }

        val builder = AlertDialog.Builder(requireContext())
        builder.setView(view)

        val dialog = builder.create()
        // Làm cho nền dialog trong suốt nếu bạn có dùng bo góc trong XML
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        return dialog
    }

    private fun initViews(view: View) {
        // QUAN TRỌNG: Phải là view.findViewById
        tvTitle = view.findViewById(R.id.tvTitle)
        tvSongCount = view.findViewById(R.id.tvSongCount)
        etSearchSong = view.findViewById(R.id.etSearchSong)
        recyclerPlaylistSongs = view.findViewById(R.id.recyclerPlaylistSongs)
        recyclerAllSongs = view.findViewById(R.id.recyclerAllSongs)

        tvTitle.text = "Quản lý bài hát - $playlistName"
    }

    private fun setupAdapters() {
        // Adapter cho danh sách bài hát ĐANG CÓ trong playlist (để xóa)
        playlistSongAdapter = PlaylistSongAdapter { song ->
            removeSongFromPlaylist(song)
        }

        // Adapter cho danh sách bài hát CHƯA CÓ (để thêm)
        addSongAdapter = AddSongToPlaylistAdapter { song ->
            addSongToPlaylist(song)
        }

        recyclerPlaylistSongs.layoutManager = LinearLayoutManager(requireContext())
        recyclerPlaylistSongs.adapter = playlistSongAdapter

        recyclerAllSongs.layoutManager = LinearLayoutManager(requireContext())
        recyclerAllSongs.adapter = addSongAdapter
    }

    private fun loadDataSafe() {
        if (!isAdded) return

        val playlistSongs = db.getSongsInPlaylist(playlistId)
        val notInPlaylist = db.getSongsNotInPlaylist(playlistId)

        playlistSongAdapter.submitList(playlistSongs)
        addSongAdapter.submitList(notInPlaylist)

        availableSongs = notInPlaylist
        tvSongCount.text = "Bài hát (${playlistSongs.size})"
    }

    private fun addSongToPlaylist(song: Song) {
        val success = db.addSongToPlaylist(playlistId, song.id)
        if (success) {
            loadDataSafe()
            etSearchSong.text.clear() // Xóa search sau khi thêm
            onDataChanged?.invoke()
        }
    }

    private fun removeSongFromPlaylist(song: Song) {
        val success = db.removeSongFromPlaylist(playlistId, song.id)
        if (success) {
            loadDataSafe()
            onDataChanged?.invoke()
        }
    }

    private fun setupSearch() {
        etSearchSong.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val query = s?.toString()?.trim().orEmpty()
                val filtered = if (query.isEmpty()) {
                    availableSongs
                } else {
                    availableSongs.filter {
                        it.title.contains(query, ignoreCase = true) ||
                                it.artist.contains(query, ignoreCase = true)
                    }
                }
                addSongAdapter.submitList(filtered)
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    override fun onDestroyView() {
        // Giải phóng adapter để tránh memory leak
        recyclerPlaylistSongs.adapter = null
        recyclerAllSongs.adapter = null
        super.onDestroyView()
    }
}