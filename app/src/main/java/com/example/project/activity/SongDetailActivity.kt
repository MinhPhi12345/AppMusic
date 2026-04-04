package com.example.project.activity

import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.example.project.R
import com.example.project.database.SongDatabaseHelper
import com.example.project.model.Song

class SongDetailActivity : AppCompatActivity() {

    private lateinit var imgCover: ImageView
    private lateinit var tvTitle: TextView
    private lateinit var tvArtist: TextView
    private lateinit var btnPlay: ImageView
    private lateinit var btnBack: ImageView
    private lateinit var btnFavorite: ImageView
    private lateinit var btnTabCover: Button
    private lateinit var btnTabLyrics: Button
    private lateinit var lyricsLayout: ScrollView
    private lateinit var tvLyrics: TextView
    private lateinit var seekBar: SeekBar
    private lateinit var tvCurrentTime: TextView
    private lateinit var tvDuration: TextView
    private lateinit var btnNext: ImageView
    private lateinit var btnPrev: ImageView

    private var mediaPlayer: MediaPlayer? = null
    private lateinit var dbHelper: SongDatabaseHelper
    private var currentSongId: Long = -1
    private var isFavorite: Boolean = false

    // Danh sách nhạc đang phát để chuyển bài
    private var currentSongList: List<Song> = listOf()
    private var currentIndex: Int = -1

    private val handler = Handler(Looper.getMainLooper())
    private val updateRunnable = object : Runnable {
        override fun run() {
            mediaPlayer?.let {
                try {
                    if (it.isPlaying) {
                        seekBar.progress = it.currentPosition
                        tvCurrentTime.text = formatTime(it.currentPosition)
                    }
                } catch (e: Exception) {
                    // Tránh lỗi khi MediaPlayer đang trong trạng thái Reset
                }
                // Luôn postDelayed để cập nhật SeekBar mượt mà
                handler.postDelayed(this, 1000)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_song_detail)

        dbHelper = SongDatabaseHelper(this)
        initViews()

        // 1. Nhận ID từ Intent
        currentSongId = intent.getLongExtra("id", -1)

        // 2. Lấy danh sách từ kho lưu trữ của MainActivity
        currentSongList = MainActivity.currentSongList
        currentIndex = currentSongList.indexOfFirst { it.id == currentSongId }

        // 3. Hiển thị thông tin lên màn hình ngay lập tức
        displaySongInfo()

        // 4. Kết nối MediaPlayer dùng chung
        mediaPlayer = MainActivity.mediaPlayer
        setupMediaPlayerUI()
        setupListeners()
    }

    private fun initViews() {
        imgCover = findViewById(R.id.imgCover)
        tvTitle = findViewById(R.id.tvTitle)
        tvArtist = findViewById(R.id.tvArtist)
        btnPlay = findViewById(R.id.btnPlay)
        btnBack = findViewById(R.id.btnBack)
        btnFavorite = findViewById(R.id.btnFavorite)
        btnTabCover = findViewById(R.id.btnCover)
        btnTabLyrics = findViewById(R.id.btnLyrics)
        lyricsLayout = findViewById(R.id.lyricsLayout)
        tvLyrics = findViewById(R.id.tvLyrics)
        seekBar = findViewById(R.id.seekBar)
        tvCurrentTime = findViewById(R.id.tvCurrentTime)
        tvDuration = findViewById(R.id.tvDuration)
        btnNext = findViewById(R.id.btnNext)
        btnPrev = findViewById(R.id.btnPrev)
    }

    private fun displaySongInfo() {
        if (currentIndex == -1 || currentSongList.isEmpty()) return

        val currentSong = currentSongList[currentIndex]
        currentSongId = currentSong.id

        // Cập nhật text từ dữ liệu thực tế trong danh sách
        tvTitle.text = currentSong.title
        tvArtist.text = currentSong.artist
        tvLyrics.text = currentSong.lyrics ?: "Chưa có lời bài hát"

        isFavorite = dbHelper.isSongFavorite(currentSongId)
        updateFavoriteIcon()

        Glide.with(this)
            .load(currentSong.coverPath)
            .placeholder(R.drawable.ic_music)
            .error(R.drawable.ic_music)
            .into(imgCover)
    }

    private fun setupMediaPlayerUI() {
        mediaPlayer?.let {
            try {
                seekBar.max = it.duration
                tvDuration.text = formatTime(it.duration)
                seekBar.progress = it.currentPosition
                tvCurrentTime.text = formatTime(it.currentPosition)
                updatePlayPauseIcon()

                handler.removeCallbacks(updateRunnable)
                handler.post(updateRunnable)

                // Khi bài hát tự chạy hết -> Chuyển sang bài tiếp theo
                it.setOnCompletionListener {
                    playNextSong()
                }
            } catch (e: Exception) {
                Log.e("UI_ERROR", "MediaPlayer chưa sẵn sàng: ${e.message}")
            }
        }
    }

    private fun setupListeners() {
        btnBack.setOnClickListener { finish() }

        selectTab(true)
        btnTabCover.setOnClickListener { selectTab(true) }
        btnTabLyrics.setOnClickListener { selectTab(false) }

        btnFavorite.setOnClickListener {
            if (currentSongId != -1L) {
                isFavorite = !isFavorite
                updateFavoriteIcon()
                dbHelper.toggleFavorite(currentSongId, isFavorite)
            }
        }

        btnPlay.setOnClickListener {
            mediaPlayer?.let {
                if (it.isPlaying) it.pause() else it.start()
                updatePlayPauseIcon()
            }
        }

        btnNext.setOnClickListener { playNextSong() }
        btnPrev.setOnClickListener { playPreviousSong() }

        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    mediaPlayer?.seekTo(progress)
                    tvCurrentTime.text = formatTime(progress)
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar) {}
            override fun onStopTrackingTouch(seekBar: SeekBar) {}
        })
    }

    private fun playNextSong() {
        if (currentSongList.isEmpty()) return
        currentIndex = (currentIndex + 1) % currentSongList.size
        startNewSong()
    }

    private fun playPreviousSong() {
        if (currentSongList.isEmpty()) return
        currentIndex = if (currentIndex <= 0) currentSongList.size - 1 else currentIndex - 1
        startNewSong()
    }

    private fun startNewSong() {
        // 1. Ngừng handler ngay lập tức để không truy cập vào Player cũ đang bị reset bên MainActivity
        handler.removeCallbacks(updateRunnable)

        val nextSong = currentSongList[currentIndex]

        // 2. Ra lệnh cho MainActivity thực hiện việc thay đổi nguồn âm thanh
        (MainActivity.instance as? MainActivity)?.playSong(nextSong)

        // 3. Ép giao diện hiển thị thông tin bài mới ngay lập tức
        displaySongInfo()

        // 4. Đồng bộ lại UI sau một khoảng trễ an toàn (600ms) để đợi MainActivity prepareAsync() xong
        handler.postDelayed({
            mediaPlayer = MainActivity.mediaPlayer
            setupMediaPlayerUI()
        }, 600)
    }

    private fun selectTab(isCoverSelected: Boolean) {
        val colorSelected = ContextCompat.getColor(this, R.color.colorAccent)
        val colorNotSelected = ContextCompat.getColor(this, R.color.colorTabUnselected)
        if (isCoverSelected) {
            imgCover.visibility = View.VISIBLE
            lyricsLayout.visibility = View.GONE
            btnTabCover.setBackgroundColor(colorSelected)
            btnTabLyrics.setBackgroundColor(colorNotSelected)
        } else {
            imgCover.visibility = View.GONE
            lyricsLayout.visibility = View.VISIBLE
            btnTabCover.setBackgroundColor(colorNotSelected)
            btnTabLyrics.setBackgroundColor(colorSelected)
        }
    }

    private fun updateFavoriteIcon() {
        btnFavorite.setImageResource(if (isFavorite) R.drawable.ic_favorite else R.drawable.ic_favorite_border)
    }

    private fun updatePlayPauseIcon() {
        btnPlay.setImageResource(if (mediaPlayer?.isPlaying == true) R.drawable.ic_pause else R.drawable.ic_play)
    }

    private fun formatTime(ms: Int): String {
        val minutes = ms / 1000 / 60
        val seconds = ms / 1000 % 60
        return String.format("%d:%02d", minutes, seconds)
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(updateRunnable)
        mediaPlayer = null
    }
}