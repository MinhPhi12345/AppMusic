package com.example.project.fragment

import android.app.AlertDialog
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.project.R
import com.example.project.adapter.AdminSongAdapter
import com.example.project.database.SongDatabaseHelper
import com.example.project.model.Song
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.TextInputEditText
import java.io.File

class AdminSongsFragment : Fragment() {

    private lateinit var recyclerSongs: RecyclerView
    private lateinit var layoutEmptySongs: LinearLayout

    private lateinit var db: SongDatabaseHelper
    private lateinit var adapter: AdminSongAdapter

    private var allSongs: List<Song> = listOf()

    private var selectedImageUri: Uri? = null
    private var selectedAudioUri: Uri? = null

    private var currentAudioTextView: TextView? = null
    private var currentImageView: ImageView? = null

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            selectedImageUri = it
            currentImageView?.setImageURI(it)
        }
    }

    private var selectedDuration: String = ""

    private val pickAudioLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            selectedAudioUri = it

            val retriever = android.media.MediaMetadataRetriever()
            retriever.setDataSource(requireContext(), it)

            val durationStr = retriever.extractMetadata(
                android.media.MediaMetadataRetriever.METADATA_KEY_DURATION
            )

            retriever.release()

            val durationMs = durationStr?.toLongOrNull() ?: 0L

            val minutes = (durationMs / 1000) / 60
            val seconds = (durationMs / 1000) % 60

            selectedDuration = String.format("%02d:%02d", minutes, seconds)

            Toast.makeText(requireContext(), "Đã chọn file: $selectedDuration", Toast.LENGTH_SHORT).show()

            val name = getFileName(it)

            currentAudioTextView?.text = "$name • $selectedDuration"
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        val view = inflater.inflate(R.layout.fragment_admin_songs, container, false)

        recyclerSongs = view.findViewById(R.id.recyclerSongs)
        layoutEmptySongs = view.findViewById(R.id.layoutEmptySongs)

        db = SongDatabaseHelper(requireContext())

        adapter = AdminSongAdapter(
            onEditClick = { song -> showSongDialog(song) },
            onDeleteClick = { song ->
                db.deleteSong(song.id)
                loadSongs()
            }
        )

        recyclerSongs.layoutManager = LinearLayoutManager(requireContext())
        recyclerSongs.adapter = adapter

        loadSongs()

        return view
    }

    fun openAddSongDialog() {
        showSongDialog()
    }

    fun showSongDialog(song: Song? = null) {
        val view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_song, null)

        val tvTitle = view.findViewById<TextView>(R.id.tvTitle)
        val etTitle = view.findViewById<TextInputEditText>(R.id.etTitle)
        val etArtist = view.findViewById<TextInputEditText>(R.id.etArtist)
        val etAlbum = view.findViewById<TextInputEditText>(R.id.etAlbum)
        val etLyrics = view.findViewById<TextInputEditText>(R.id.etLyrics)
        val spinnerGenre = view.findViewById<AutoCompleteTextView>(R.id.spinnerGenre)

        val cardSongCover = view.findViewById<MaterialCardView>(R.id.cardSongCover)
        val imgPreview = view.findViewById<ImageView>(R.id.imgCoverPreview)

        val cardChooseAudio = view.findViewById<MaterialCardView>(R.id.btnChooseAudio)
        val tvAudioName = view.findViewById<TextView>(R.id.tvAudioName)

        val switchPublic = view.findViewById<MaterialSwitch>(R.id.switchPublic)

        val btnClose = view.findViewById<ImageButton>(R.id.btnClose)
        val btnCancel = view.findViewById<MaterialButton>(R.id.btnCancel)
        val btnSave = view.findViewById<MaterialButton>(R.id.btnSave)

        val genres = listOf(
            "Nhạc Trẻ", "Bolero", "Pop", "Rock",
            "EDM", "Hip Hop", "R&B", "Jazz",
            "Indie", "Acoustic", "Nhạc Phim", "Lofi"
        )
        spinnerGenre.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, genres))

        currentImageView = imgPreview
        currentAudioTextView = tvAudioName

        val dialog = AlertDialog.Builder(requireContext()).setView(view).create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val isEdit = song != null
        selectedImageUri = null
        selectedAudioUri = null
        selectedDuration = ""

        if (isEdit) {
            tvTitle.text = "Chỉnh sửa bài hát"
            btnSave.text = "Cập nhật"

            etTitle.setText(song!!.title)
            etArtist.setText(song.artist)
            etAlbum.setText(song.album ?: "")
            etLyrics.setText(song.lyrics ?: "")

            switchPublic.isChecked = (song.isPublic == 1)

            val currentGenres = db.getGenresForSong(song.id)
            if (currentGenres.isNotEmpty()) {
                spinnerGenre.setText(currentGenres[0], false)
            }

            if (!song.duration.isNullOrEmpty()) {
                val oldAudioName = song.audioPath?.substringAfterLast("/") ?: "File hiện tại"
                tvAudioName.text = "$oldAudioName • ${song.duration}"
            } else {
                tvAudioName.text = "Chưa có file nhạc"
            }

            if (!song.coverPath.isNullOrEmpty()) {
                val file = File(song.coverPath)
                if (file.exists()) {
                    imgPreview.setImageURI(Uri.fromFile(file))
                }
            }
        } else {
            tvTitle.text = "Thêm bài hát mới"
            btnSave.text = "Thêm bài hát"
            tvAudioName.text = "Chưa chọn file nhạc"
            switchPublic.isChecked = true
        }

        cardSongCover.setOnClickListener { pickImageLauncher.launch("image/*") }
        cardChooseAudio.setOnClickListener { pickAudioLauncher.launch("audio/*") }

        btnClose.setOnClickListener { dialog.dismiss() }
        btnCancel.setOnClickListener { dialog.dismiss() }

        btnSave.setOnClickListener {
            val title = etTitle.text.toString().trim()
            val artist = etArtist.text.toString().trim()
            val album = etAlbum.text.toString().trim()
            val lyrics = etLyrics.text.toString().trim()
            val selectedGenre = spinnerGenre.text.toString().trim()

            if (title.isEmpty() || artist.isEmpty()) {
                Toast.makeText(requireContext(), "Nhập thiếu thông tin", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (!isEdit && selectedAudioUri == null) {
                Toast.makeText(requireContext(), "Chưa chọn file nhạc", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val isPublicValue = if (switchPublic.isChecked) 1 else 0

            if (isEdit) {
                // ĐÃ SỬA CHỮA: Ép các ID rác (0 hoặc -1) về -1L để Database tự động chuyển thành NULL
                val safeAlbumId = if (song!!.albumId <= 0L) -1L else song.albumId

                val success = db.updateSong(
                    id = song.id,
                    title = title,
                    artist = artist,
                    album = album.ifEmpty { null },
                    durationMs = selectedDuration.ifEmpty { song.duration },
                    lyrics = lyrics.ifEmpty { null },
                    coverUri = selectedImageUri,
                    audioUri = selectedAudioUri,
                    albumId = safeAlbumId, // Truyền ID đã được "làm sạch" vào đây
                    isPublic = isPublicValue
                )

                if (success) {
                    if (selectedGenre.isNotEmpty()) {
                        val oldGenres = db.getGenresForSong(song.id)
                        for (old in oldGenres) db.removeGenreFromSong(song.id, old)
                        db.addGenreToSong(song.id, selectedGenre)
                    }
                    Toast.makeText(requireContext(), "Cập nhật thành công", Toast.LENGTH_SHORT).show()
                    loadSongs()
                    dialog.dismiss()
                } else {
                    // Cảnh báo nếu Database từ chối
                    Toast.makeText(requireContext(), "Lỗi Database: Không thể lưu cập nhật!", Toast.LENGTH_LONG).show()
                }
            } else {
                val newSongId = db.insertSong(
                    title = title,
                    artist = artist,
                    album = album.ifEmpty { null },
                    durationMs = selectedDuration,
                    lyrics = lyrics.ifEmpty { null },
                    coverUri = selectedImageUri,
                    audioUri = selectedAudioUri,
                    isPublic = isPublicValue
                )
                if (newSongId != -1L) {
                    if (selectedGenre.isNotEmpty()) {
                        db.addGenreToSong(newSongId, selectedGenre)
                    }
                    Toast.makeText(requireContext(), "Thêm thành công", Toast.LENGTH_SHORT).show()
                    loadSongs()
                    dialog.dismiss()
                } else {
                    Toast.makeText(requireContext(), "Lỗi Database: Không thể thêm bài hát!", Toast.LENGTH_LONG).show()
                }
            }
        }

        dialog.show()
    }

    private fun loadSongs() {
        allSongs = db.getAllSongsForAdmin()

        adapter.submitList(allSongs)

        if (allSongs.isEmpty()) {
            layoutEmptySongs.visibility = View.VISIBLE
            recyclerSongs.visibility = View.GONE
        } else {
            layoutEmptySongs.visibility = View.GONE
            recyclerSongs.visibility = View.VISIBLE
        }
    }

    fun filterSongs(query: String) {
        val filtered = allSongs.filter {
            it.title.contains(query, true) || it.artist.contains(query, true)
        }
        adapter.submitList(filtered)
    }

    private fun getFileName(uri: Uri): String {
        var result: String? = null
        if (uri.scheme == "content") {
            requireContext().contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (index != -1) result = cursor.getString(index)
                }
            }
        }
        if (result == null) {
            result = uri.path
            val cut = result?.lastIndexOf('/') ?: -1
            if (cut != -1) result = result?.substring(cut + 1)
        }
        return result ?: "audio_file_${System.currentTimeMillis()}.mp3"
    }
}