package com.example.project.fragment

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.project.R
import com.example.project.adapter.AdminSongAdapter
import com.example.project.database.SongDatabaseHelper
import com.example.project.model.Song
import com.google.android.material.textfield.TextInputEditText
import android.net.Uri
import com.example.project.shared.formatDuration
import androidx.activity.result.contract.ActivityResultContracts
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
            val name = it.lastPathSegment ?: "audio"

            currentAudioTextView?.text = "$name • $selectedDuration"
        }
    }

    private var currentImageView: ImageView? = null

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

            onEditClick = { song ->
                showSongDialog(song)
            },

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

    /**
     * Mở dialog thêm bài hát
     */
    fun openAddSongDialog() {
        showSongDialog()
    }

    /**
     * Dialog cập nhật bài hát
     */
    fun showSongDialog(song: Song? = null) {
        val view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_song, null)

        val tvTitle = view.findViewById<TextView>(R.id.tvTitle)
        val tvSubtitle = view.findViewById<TextView>(R.id.tvSubtitle)
        val etTitle = view.findViewById<TextInputEditText>(R.id.etTitle)
        val etArtist = view.findViewById<TextInputEditText>(R.id.etArtist)
        val etAlbum = view.findViewById<TextInputEditText>(R.id.etAlbum)
        val etLyrics = view.findViewById<TextInputEditText>(R.id.etLyrics)
        val tvAudioName = view.findViewById<TextView>(R.id.tvAudioName)
        val imgPreview = view.findViewById<ImageView>(R.id.imgCoverPreview)
        val spinnerGenre = view.findViewById<AutoCompleteTextView>(R.id.spinnerGenre)

        val btnChooseImage = view.findViewById<Button>(R.id.btnChooseImage)
        val btnChooseAudio = view.findViewById<Button>(R.id.btnChooseAudio)
        val btnClose = view.findViewById<ImageButton>(R.id.btnClose)
        val btnCancel = view.findViewById<Button>(R.id.btnCancel)
        val btnSave = view.findViewById<Button>(R.id.btnSave)

        // Setup Dropdown Thể loại
        val genres = listOf(
            "Nhạc Trẻ", "Bolero", "Pop", "Rock", 
            "EDM", "Hip Hop", "R&B", "Jazz", 
            "Indie", "Acoustic", "Nhạc Phim", "Lofi"
        )
        val genreAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, genres)
        spinnerGenre.setAdapter(genreAdapter)

        currentImageView = imgPreview
        currentAudioTextView = tvAudioName

        val dialog = AlertDialog.Builder(requireContext()).setView(view).create()

        val isEdit = song != null

        // Reset khi mở dialog
        selectedImageUri = null
        selectedAudioUri = null

        if (isEdit) {
            tvTitle.text = "Chỉnh sửa bài hát"
            tvSubtitle.text = "Cập nhật thông tin bài hát"
            btnSave.text = "Cập nhật"

            etTitle.setText(song!!.title)
            etArtist.setText(song.artist)
            etAlbum.setText(song.album ?: "")
            etLyrics.setText(song.lyrics ?: "")

            // Lấy thể loại hiện tại của bài hát (lấy cái đầu tiên nếu có nhiều)
            val currentGenres = db.getGenresForSong(song.id)
            if (currentGenres.isNotEmpty()) {
                spinnerGenre.setText(currentGenres[0], false)
            }

            // HIỂN THỊ FILE NHẠC + THỜI LƯỢNG HIỆN TẠI
            if (!song.duration.isNullOrEmpty()) {
                tvAudioName.text = "File hiện tại • ${song.duration}"
            } else {
                tvAudioName.text = "Chưa có file nhạc"
            }

            // Load ảnh bìa cũ
            if (!song.coverPath.isNullOrEmpty()) {
                val file = File(song.coverPath)
                if (file.exists()) {
                    imgPreview.setImageURI(Uri.fromFile(file))
                }
            }
        } else {
            tvTitle.text = "Thêm bài hát mới"
            tvSubtitle.text = "Điền thông tin bài hát"
            btnSave.text = "Thêm bài hát"
            tvAudioName.text = "Chưa chọn file nhạc"
        }

        // Chọn ảnh
        btnChooseImage.setOnClickListener { pickImageLauncher.launch("image/*") }
        imgPreview.setOnClickListener { pickImageLauncher.launch("image/*") }

        // Chọn audio mới → cập nhật thời lượng
        btnChooseAudio.setOnClickListener {
            pickAudioLauncher.launch("audio/*")
        }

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

            if (isEdit) {
                val success = db.updateSong(
                    id = song!!.id,
                    title = title,
                    artist = artist,
                    album = album.ifEmpty { null },
                    durationMs = selectedDuration.ifEmpty { song.duration },
                    lyrics = lyrics.ifEmpty { null },
                    coverUri = selectedImageUri,
                    audioUri = selectedAudioUri
                )
                if (success) {
                    // Cập nhật thể loại
                    if (selectedGenre.isNotEmpty()) {
                        // Xóa các thể loại cũ (nếu muốn 1 bài 1 thể loại tại màn hình này)
                        val oldGenres = db.getGenresForSong(song.id)
                        for (old in oldGenres) db.removeGenreFromSong(song.id, old)
                        db.addGenreToSong(song.id, selectedGenre)
                    }
                    Toast.makeText(requireContext(), "Cập nhật thành công", Toast.LENGTH_SHORT).show()
                }
            } else {
                val newSongId = db.insertSong(
                    title = title,
                    artist = artist,
                    album = album.ifEmpty { null },
                    durationMs = selectedDuration,
                    lyrics = lyrics.ifEmpty { null },
                    coverUri = selectedImageUri,
                    audioUri = selectedAudioUri
                )
                if (newSongId != -1L && selectedGenre.isNotEmpty()) {
                    db.addGenreToSong(newSongId, selectedGenre)
                }
                Toast.makeText(requireContext(), "Thêm thành công", Toast.LENGTH_SHORT).show()
            }

            loadSongs()
            dialog.dismiss()
        }

        dialog.show()
    }
    /**
     * Load danh sách bài hát
     */
    private fun loadSongs() {

        allSongs = db.getAllSongs()

        adapter.submitList(allSongs)

        if (allSongs.isEmpty()) {

            layoutEmptySongs.visibility = View.VISIBLE
            recyclerSongs.visibility = View.GONE

        } else {

            layoutEmptySongs.visibility = View.GONE
            recyclerSongs.visibility = View.VISIBLE

        }
    }

    /**
     * Search bài hát
     */
    fun filterSongs(query: String) {

        val filtered = allSongs.filter {

            it.title.contains(query, true) ||
                    it.artist.contains(query, true)

        }

        adapter.submitList(filtered)
    }
}