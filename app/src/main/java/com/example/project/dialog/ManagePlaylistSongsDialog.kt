package com.example.project.dialog

import android.app.Dialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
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
import com.example.project.utils.SessionManager // Bổ sung để lấy ID nghệ sĩ

class ManagePlaylistSongsDialog(
    private val playlistId: Long,
    private val playlistName: String,
    private val isAlbum: Boolean = false, // ĐÃ THÊM BIẾN NÀY
    private val onDataChanged: (() -> Unit)? = null
) : DialogFragment() {

    private lateinit var db: SongDatabaseHelper
    private lateinit var sessionManager: SessionManager
    private lateinit var tvTitle: TextView
    private lateinit var tvSongCount: TextView
    private lateinit var etSearchSong: EditText
    private lateinit var recyclerPlaylistSongs: RecyclerView
    private lateinit var recyclerAllSongs: RecyclerView

    private lateinit var playlistSongAdapter: PlaylistSongAdapter
    private lateinit var addSongAdapter: AddSongToPlaylistAdapter

    private var availableSongs: List<Song> = emptyList()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val inflater = LayoutInflater.from(requireContext())
        val view = inflater.inflate(R.layout.dialog_manager_playlist_song, null)

        db = SongDatabaseHelper(requireContext())
        sessionManager = SessionManager(requireContext())

        initViews(view)
        setupAdapters()
        loadDataSafe()
        setupSearch()

        view.findViewById<ImageButton>(R.id.btnClose)?.setOnClickListener { dismiss() }

        val dialog = AlertDialog.Builder(requireContext())
            .setView(view)
            .create()

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        return dialog
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.apply {
            val width = (resources.displayMetrics.widthPixels * 0.95).toInt()
            setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT)
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
    }

    private fun initViews(view: View) {
        tvTitle = view.findViewById(R.id.tvTitle)
        tvSongCount = view.findViewById(R.id.tvSongCount)
        etSearchSong = view.findViewById(R.id.etSearchSong)
        recyclerPlaylistSongs = view.findViewById(R.id.recyclerPlaylistSongs)
        recyclerAllSongs = view.findViewById(R.id.recyclerAllSongs)

        val prefix = if (isAlbum) "Album" else "Playlist"
        tvTitle.text = "Quản lý - $prefix $playlistName"

        dialog?.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
    }

    private fun setupAdapters() {
        playlistSongAdapter = PlaylistSongAdapter { song ->
            removeSongFromPlaylist(song)
        }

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

        // 1. LẤY NHỮNG BÀI ĐÃ CÓ
        val inListSongs = if (isAlbum) {
            db.getSongsByAlbum(playlistId)
        } else {
            db.getSongsInPlaylist(playlistId)
        }

        // 2. LẤY NHỮNG BÀI ĐỂ THÊM
        val notInListSongs = if (isAlbum) {
            // NẾU LÀ ALBUM: Chỉ hiển thị nhạc của chính Nghệ Sĩ này, mà chưa thuộc album nào
            val mySongs = db.getSongsByArtistId(sessionManager.getUserId())
            mySongs.filter { it.albumId != playlistId }
        } else {
            // NẾU LÀ PLAYLIST: Hiển thị tất cả nhạc chưa nằm trong playlist này
            db.getSongsNotInPlaylist(playlistId)
        }

        playlistSongAdapter.submitList(inListSongs)
        addSongAdapter.submitList(notInListSongs)

        availableSongs = notInListSongs
        val label = if (isAlbum) "Đang có trong Album" else "Đang có trong Playlist"
        tvSongCount.text = "$label (${inListSongs.size})"
    }

    private fun addSongToPlaylist(song: Song) {
        // NGÃ RẼ LOGIC DATABASE
        val success = if (isAlbum) {
            db.updateSong(id = song.id, albumId = playlistId)
        } else {
            db.addSongToPlaylist(playlistId, song.id)
        }

        if (success) {
            loadDataSafe()
            onDataChanged?.invoke()
        }
    }

    private fun removeSongFromPlaylist(song: Song) {
        // NGÃ RẼ LOGIC DATABASE
        val success = if (isAlbum) {
            db.updateSong(id = song.id, albumId = -1L)
        } else {
            db.removeSongFromPlaylist(playlistId, song.id)
        }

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

        etSearchSong.setOnEditorActionListener { v, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                etSearchSong.clearFocus()
                val imm = requireContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                imm.hideSoftInputFromWindow(v.windowToken, 0)
                return@setOnEditorActionListener true
            }
            false
        }
    }

    override fun onDestroyView() {
        recyclerPlaylistSongs.adapter = null
        recyclerAllSongs.adapter = null
        super.onDestroyView()
    }
}