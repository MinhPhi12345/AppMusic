package com.example.project.activity

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.project.R
import com.example.project.adapter.ArtistAlbumAdapter
import com.example.project.adapter.SongAdapter
import com.example.project.database.SongDatabaseHelper
import com.example.project.utils.SessionManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.card.MaterialCardView
import com.google.android.material.materialswitch.MaterialSwitch
import com.example.project.fragment.PlaylistDetailFragment

class ArtistStudioActivity : AppCompatActivity() {

    private lateinit var sessionManager: SessionManager
    private lateinit var dbHelper: SongDatabaseHelper

    private lateinit var albumAdapter: ArtistAlbumAdapter
    private lateinit var rvAlbums: RecyclerView
    private lateinit var rvArtistSongs: RecyclerView
    private lateinit var songAdapter: SongAdapter

    private var selectedCoverUri: Uri? = null
    private var selectedSongCoverUri: Uri? = null
    private var tempImageView: ImageView? = null

    private var editAudioUri: Uri? = null
    private var tvEditAudioName: TextView? = null

    private val primaryColor = Color.parseColor("#5E35B1")

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            selectedCoverUri = it
            selectedSongCoverUri = it
            tempImageView?.setImageURI(it)
        }
    }

    private val pickAudioLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            Handler(Looper.getMainLooper()).postDelayed({
                showAddSongDialog(uri)
            }, 300)
        }
    }

    private val editAudioLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let {
            contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            editAudioUri = it
            tvEditAudioName?.text = getFileName(it)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_artist_studio)

        sessionManager = SessionManager(this)
        dbHelper = SongDatabaseHelper(this)

        initViews()
        loadArtistAlbums()
        loadArtistSongs()
    }

    private fun initViews() {
        val btnBack = findViewById<ImageButton>(R.id.btnBack)
        val tvArtistNameTitle = findViewById<TextView>(R.id.tvArtistNameTitle)
        val btnAddNewAlbum = findViewById<MaterialButton>(R.id.btnAddNewAlbum)
        val btnAddNewSong = findViewById<MaterialButton>(R.id.btnAddNewSong)
        btnAddNewAlbum.setOnClickListener { showCreateAlbumDialog() }
        btnAddNewSong.setOnClickListener { pickAudioLauncher.launch(arrayOf("audio/*")) }


        btnBack.setOnClickListener {
            finish()
        }

        rvAlbums = findViewById(R.id.rvArtistAlbums)

        albumAdapter = ArtistAlbumAdapter(
            albums = emptyList(),
            onAlbumClick = { album ->
                val fragment = PlaylistDetailFragment().apply {
                    arguments = Bundle().apply {
                        putLong("playlist_id", album.id)
                        putString("playlist_name", album.name)
                        putString("playlist_cover_path", album.coverPath)
                        putBoolean("is_album", true)
                        putBoolean("is_manage_mode", true)
                    }
                }

                supportFragmentManager.beginTransaction()
                    .setCustomAnimations(R.anim.slide_in_right, R.anim.fade_out, R.anim.fade_in, R.anim.slide_out_right)
                    .replace(R.id.fragment_container, fragment)
                    .addToBackStack(null)
                    .commit()
            },
            onEdit = { album -> showEditAlbumDialog(album) },
            onDelete = { album -> confirmDeleteAlbum(album) }
        )
        rvAlbums.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        rvAlbums.adapter = albumAdapter

        rvArtistSongs = findViewById(R.id.rvArtistSongs)
        rvArtistSongs.layoutManager = LinearLayoutManager(this)

        songAdapter = SongAdapter(
            primaryColor = primaryColor,
            onSongClick = { song ->
                val mainApp = MainActivity.instance
                if (mainApp != null) {
                    mainApp.playSong(song, songAdapter.currentList)
                    Toast.makeText(this, "Đang phát: ${song.title}", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Không tìm thấy trình phát", Toast.LENGTH_SHORT).show()
                }
            },
            onEditClick = { song -> showEditSongDialog(song) },
            onDeleteClick = { song -> confirmDeleteSong(song) },
            isManageView = true
        )
        rvArtistSongs.adapter = songAdapter

        tvArtistNameTitle.text = "Studio của ${sessionManager.getUsername() ?: "Nghệ sĩ"}"

        supportFragmentManager.addOnBackStackChangedListener {
            val headerStudio = findViewById<View>(R.id.headerStudio)

            if (supportFragmentManager.backStackEntryCount > 0) {
                headerStudio.visibility = View.GONE
            } else {
                headerStudio.visibility = View.VISIBLE
                loadArtistAlbums()
                loadArtistSongs()
            }
        }
    }

    private fun loadArtistAlbums() {
        val albums = dbHelper.getAlbumsByArtist(sessionManager.getUserId())
        albumAdapter.updateData(albums)

        val tvAlbumCount = findViewById<TextView>(R.id.tvTotalAlbums)
        tvAlbumCount?.text = albums.size.toString()
    }

    private fun loadArtistSongs() {
        val songs = dbHelper.getSongsByArtistId(sessionManager.getUserId())
        songAdapter.submitList(songs)

        val tvSongCount = findViewById<TextView>(R.id.tvTotalSongs)
        tvSongCount?.text = songs.size.toString()
    }

    private fun showCreateAlbumDialog() {
        selectedCoverUri = null
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_create_album, null)
        val dialog = MaterialAlertDialogBuilder(this).setView(dialogView).setCancelable(false).create()

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val edtName = dialogView.findViewById<EditText>(R.id.edtDialogAlbumName)
        val imgCover = dialogView.findViewById<ImageView>(R.id.imgDialogAlbumCover)
        val switchAlbumPublic = dialogView.findViewById<MaterialSwitch>(R.id.switchAlbumPublic)
        val btnCreate = dialogView.findViewById<MaterialButton>(R.id.btnDialogCreate)

        dialogView.findViewById<MaterialCardView>(R.id.cardAlbumCover).setOnClickListener {
            tempImageView = imgCover
            pickImageLauncher.launch("image/*")
        }

        btnCreate.setOnClickListener {
            val name = edtName.text.toString().trim()
            if (name.isNotEmpty()) {
                val isPublic = if (switchAlbumPublic?.isChecked == true) 1 else 0
                val newId = dbHelper.insertAlbum(name, sessionManager.getUserId(), selectedCoverUri, isPublic)
                if (newId != -1L) {
                    loadArtistAlbums()
                    dialog.dismiss()
                    Toast.makeText(this, "Đã tạo Album mới thành công", Toast.LENGTH_SHORT).show()
                }
            }
        }
        dialogView.findViewById<MaterialButton>(R.id.btnDialogCancel).setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private fun confirmDeleteSong(song: com.example.project.model.Song) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Xóa bài hát?")
            .setMessage("Bài hát này sẽ bị xóa vĩnh viễn.")
            .setNegativeButton("Hủy", null)
            .setPositiveButton("Xóa") { _, _ ->
                if (dbHelper.deleteSong(song.id)) {
                    loadArtistSongs()
                    loadArtistAlbums()
                    Toast.makeText(this, "Đã xóa bài hát", Toast.LENGTH_SHORT).show()
                }
            }.show()
    }

    private fun confirmDeleteAlbum(album: com.example.project.model.Playlist) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Xóa Album?")
            .setMessage("Hành động này sẽ xóa Album và TẤT CẢ bài hát bên trong. Bạn có chắc chắn không?")
            .setNegativeButton("Hủy", null)
            .setPositiveButton("Xóa vĩnh viễn") { _, _ ->
                if (dbHelper.deleteAlbumOnly(album.id)) {
                    loadArtistAlbums()
                    loadArtistSongs()
                    Toast.makeText(this, "Đã xóa Album và các bài hát liên quan", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Lỗi khi xóa Album", Toast.LENGTH_SHORT).show()
                }
            }.show()
    }

    private fun showEditAlbumDialog(album: com.example.project.model.Playlist) {
        selectedCoverUri = null
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_create_album, null)
        val dialog = MaterialAlertDialogBuilder(this).setView(dialogView).setCancelable(false).create()

        // Cập nhật: Làm trong suốt nền Dialog
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val tvTitle = dialogView.findViewById<TextView>(R.id.tvDialogTitle)
        val edtName = dialogView.findViewById<EditText>(R.id.edtDialogAlbumName)
        val imgCover = dialogView.findViewById<ImageView>(R.id.imgDialogAlbumCover)
        val switchAlbumPublic = dialogView.findViewById<MaterialSwitch>(R.id.switchAlbumPublic)
        val btnSave = dialogView.findViewById<MaterialButton>(R.id.btnDialogCreate)

        tvTitle?.text = "Chỉnh sửa Album"
        btnSave?.text = "Cập nhật"
        edtName.setText(album.name)
        switchAlbumPublic?.isChecked = (album.type == 1)

        if (!album.coverPath.isNullOrEmpty()) {
            Glide.with(this).load(album.coverPath).into(imgCover)
        }

        dialogView.findViewById<MaterialCardView>(R.id.cardAlbumCover).setOnClickListener {
            tempImageView = imgCover
            pickImageLauncher.launch("image/*")
        }

        btnSave.setOnClickListener {
            val name = edtName.text.toString().trim()
            if (name.isNotEmpty()) {
                val isPublic = if (switchAlbumPublic?.isChecked == true) 1 else 0
                val success = dbHelper.updateAlbum(album.id, name, selectedCoverUri, isPublic)

                if (success) {
                    loadArtistAlbums()
                    loadArtistSongs()
                    dialog.dismiss()
                    Toast.makeText(this, "Đã cập nhật trạng thái Album thành công", Toast.LENGTH_SHORT).show()
                }
            }
        }
        dialogView.findViewById<MaterialButton>(R.id.btnDialogCancel).setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private fun showAddSongDialog(audioUri: Uri) {
        if (isFinishing || isDestroyed) return
        selectedSongCoverUri = null
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_studio_add_song, null)
        val dialog = MaterialAlertDialogBuilder(this).setView(dialogView).setCancelable(false).create()

        // Cập nhật: Làm trong suốt nền Dialog
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val etTitle = dialogView.findViewById<EditText>(R.id.etSongTitle)
        val etLyrics = dialogView.findViewById<EditText>(R.id.etLyrics)
        val tvAudioName = dialogView.findViewById<TextView>(R.id.tvAudioName)
        val spinnerAlbum = dialogView.findViewById<AutoCompleteTextView>(R.id.spinnerAlbum)
        val switchPublic = dialogView.findViewById<MaterialSwitch>(R.id.switchPublic)
        val imgPreview = dialogView.findViewById<ImageView>(R.id.imgSongPreview)
        val cardSongCover = dialogView.findViewById<MaterialCardView>(R.id.cardSongCover)

        tvAudioName.text = getFileName(audioUri)

        cardSongCover.setOnClickListener {
            tempImageView = imgPreview
            pickImageLauncher.launch("image/*")
        }

        val defaultAlbumLabel = "Không thêm"
        val albums = dbHelper.getAlbumsByArtist(sessionManager.getUserId())
        val albumNames = mutableListOf(defaultAlbumLabel)
        albumNames.addAll(albums.map { it.name })
        spinnerAlbum.setAdapter(ArrayAdapter(this, android.R.layout.simple_list_item_1, albumNames))
        spinnerAlbum.setText(defaultAlbumLabel, false)

        dialogView.findViewById<MaterialButton>(R.id.btnSave).setOnClickListener {
            val title = etTitle.text.toString().trim()
            if (title.isEmpty()) { etTitle.error = "Nhập tên bài hát"; return@setOnClickListener }

            val selectedAlbumName = spinnerAlbum.text.toString()
            val albumId = if (selectedAlbumName == defaultAlbumLabel) -1L else albums.find { it.name == selectedAlbumName }?.id ?: -1L
            val isPublicValue = if (switchPublic?.isChecked == true) 1 else 0

            val success = dbHelper.insertSong(
                title = title,
                artist = sessionManager.getUsername() ?: "Artist",
                audioUri = audioUri,
                coverUri = selectedSongCoverUri,
                albumId = albumId,
                lyrics = etLyrics.text.toString(),
                isPublic = isPublicValue,
                artistId = sessionManager.getUserId()
            )

            if (success != -1L) {
                loadArtistSongs()
                loadArtistAlbums()
                dialog.dismiss()
                Toast.makeText(this, "Đã tải lên bài hát thành công", Toast.LENGTH_SHORT).show()
            }
        }
        dialogView.findViewById<MaterialButton>(R.id.btnCancel).setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private fun showEditSongDialog(song: com.example.project.model.Song) {
        selectedSongCoverUri = null
        editAudioUri = null
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_studio_add_song, null)
        val dialog = MaterialAlertDialogBuilder(this).setView(dialogView).setCancelable(false).create()

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val tvTitle = dialogView.findViewById<TextView>(R.id.tvDialogTitle)
        val etTitle = dialogView.findViewById<EditText>(R.id.etSongTitle)
        val etLyrics = dialogView.findViewById<EditText>(R.id.etLyrics)
        val tvAudioName = dialogView.findViewById<TextView>(R.id.tvAudioName)
        val spinnerAlbum = dialogView.findViewById<AutoCompleteTextView>(R.id.spinnerAlbum)
        val switchPublic = dialogView.findViewById<MaterialSwitch>(R.id.switchPublic)
        val imgPreview = dialogView.findViewById<ImageView>(R.id.imgSongPreview)
        val cardSongCover = dialogView.findViewById<MaterialCardView>(R.id.cardSongCover)
        val btnChooseAudio = dialogView.findViewById<MaterialCardView>(R.id.btnChooseAudio)

        tvTitle.text = "Chỉnh sửa bài hát"
        etTitle.setText(song.title)
        etLyrics.setText(song.lyrics)
        tvAudioName.text = "Giữ nguyên file cũ"
        switchPublic.isChecked = (song.isPublic == 1)

        if (!song.coverPath.isNullOrEmpty()) {
            Glide.with(this).load(song.coverPath).into(imgPreview)
        }

        tvEditAudioName = tvAudioName
        btnChooseAudio.setOnClickListener { editAudioLauncher.launch(arrayOf("audio/*")) }

        cardSongCover.setOnClickListener {
            tempImageView = imgPreview
            pickImageLauncher.launch("image/*")
        }

        val defaultAlbumLabel = "Không thêm"
        val albums = dbHelper.getAlbumsByArtist(sessionManager.getUserId())
        val albumNames = mutableListOf(defaultAlbumLabel)
        albumNames.addAll(albums.map { it.name })
        spinnerAlbum.setAdapter(ArrayAdapter(this, android.R.layout.simple_list_item_1, albumNames))

        val currentAlbum = albums.find { it.id == song.albumId }
        spinnerAlbum.setText(currentAlbum?.name ?: defaultAlbumLabel, false)

        dialogView.findViewById<MaterialButton>(R.id.btnSave).setOnClickListener {
            val title = etTitle.text.toString().trim()
            if (title.isEmpty()) return@setOnClickListener

            val selectedAlbumName = spinnerAlbum.text.toString()
            val albumId = if (selectedAlbumName == defaultAlbumLabel) -1L else albums.find { it.name == selectedAlbumName }?.id ?: -1L
            val isPublicValue = if (switchPublic.isChecked) 1 else 0

            val success = dbHelper.updateSong(
                id = song.id,
                title = title,
                lyrics = etLyrics.text.toString(),
                albumId = albumId,
                isPublic = isPublicValue,
                coverUri = selectedSongCoverUri,
                audioUri = editAudioUri
            )

            if (success) {
                loadArtistSongs()
                loadArtistAlbums()
                dialog.dismiss()
                Toast.makeText(this, "Đã cập nhật bài hát", Toast.LENGTH_SHORT).show()
            }
        }
        dialogView.findViewById<MaterialButton>(R.id.btnCancel).setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private fun getFileName(uri: Uri): String {
        var result: String? = null
        if (uri.scheme == "content") {
            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1) result = cursor.getString(nameIndex)
                }
            }
        }
        if (result == null) {
            result = uri.path
            val cut = result?.lastIndexOf('/') ?: -1
            if (cut != -1) result = result?.substring(cut + 1)
        }
        return result ?: "file_audio"
    }
}