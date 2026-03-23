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

class SongDetailActivity : AppCompatActivity() {

    // Views cơ bản
    private lateinit var imgCover: ImageView
    private lateinit var tvTitle: TextView
    private lateinit var tvArtist: TextView
    private lateinit var btnPlay: ImageView
    private lateinit var btnBack: ImageView
    private lateinit var btnFavorite: ImageView // Thêm ánh xạ nút tim

    // Views cho Tab
    private lateinit var btnTabCover: Button
    private lateinit var btnTabLyrics: Button
    private lateinit var lyricsLayout: ScrollView
    private lateinit var tvLyrics: TextView

    // Views điều khiển nhạc
    private lateinit var seekBar: SeekBar
    private lateinit var tvCurrentTime: TextView
    private lateinit var tvDuration: TextView
    private lateinit var btnNext: ImageView
    private lateinit var btnPrev: ImageView

    // Dữ liệu & Database
    private var mediaPlayer: MediaPlayer? = null
    private lateinit var dbHelper: SongDatabaseHelper
    private var currentSongId: Long = -1 // Cần ID để toggle favorite
    private var isFavorite: Boolean = false // Trạng thái tim hiện tại

    // Cập nhật SeekBar
    private val handler = Handler(Looper.getMainLooper())
    private val updateRunnable = object : Runnable {
        override fun run() {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    seekBar.progress = it.currentPosition
                    tvCurrentTime.text = formatTime(it.currentPosition)
                    handler.postDelayed(this, 1000) // Cập nhật mỗi giây
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_song_detail)

        dbHelper = SongDatabaseHelper(this)

        // 1. Ánh xạ Views
        initViews()

        // 2. Nhận dữ liệu từ Intent (Dữ liệu từ Database của bạn)
        currentSongId = intent.getLongExtra("id", -1)
        val title = intent.getStringExtra("title") ?: ""
        val artist = intent.getStringExtra("artist") ?: ""
        val lyrics = intent.getStringExtra("lyrics")
        val coverPath = intent.getStringExtra("coverPath")

        if (currentSongId != -1L) {
            isFavorite = dbHelper.isSongFavorite(currentSongId)
        } else {
            isFavorite = intent.getBooleanExtra("isFavorite", false)
        }
        // Sau đó mới gọi hiển thị icon
        updateFavoriteIcon()

        // 3. Hiển thị dữ liệu lên Giao diện
        tvTitle.text = title
        tvArtist.text = artist
        tvLyrics.text = lyrics ?: "Chưa có lời bài hát" // Hiện text mặc định nếu DB null
        updateFavoriteIcon() // Cập nhật hình nút tim ban đầu

        // Load ảnh bằng Glide (HÌNH ĐỨNG IM, KHÔNG XOAY)
        Glide.with(this)
            .load(coverPath)
            .placeholder(R.drawable.ic_music) // Ảnh mặc định nếu lỗi
            .into(imgCover)

        // 4. KẾT NỐI VỚI MEDIAPLAYER CỦA MAINACTIVITY (Dùng chung máy phát)
        mediaPlayer = com.example.project.activity.MainActivity.mediaPlayer

        mediaPlayer?.let {
            seekBar.max = it.duration
            tvDuration.text = formatTime(it.duration)
            seekBar.progress = it.currentPosition // Đồng bộ vị trí hiện tại
            tvCurrentTime.text = formatTime(it.currentPosition)

            // Cập nhật trạng thái nút Play ban đầu
            updatePlayPauseIcon()

            if (it.isPlaying) {
                handler.post(updateRunnable)
            }
        }

        // 5. Thiết lập sự kiện click
        setupListeners()
    }

    private fun initViews() {
        imgCover = findViewById(R.id.imgCover)
        tvTitle = findViewById(R.id.tvTitle)
        tvArtist = findViewById(R.id.tvArtist)
        btnPlay = findViewById(R.id.btnPlay)
        btnBack = findViewById(R.id.btnBack)
        btnFavorite = findViewById(R.id.btnFavorite) // Ánh xạ đúng ID trong XML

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

    private fun setupListeners() {
        btnBack.setOnClickListener { finish() }

        // --- XỬ LÝ LOGIC TAB (Fix vấn đề màu sắc bị ngược) ---

        // Mặc định: Tab Bìa nhạc đang được chọn (Tô màu đậm)
        selectTab(true)

        btnTabCover.setOnClickListener {
            selectTab(true) // Chọn Tab Cover
        }

        btnTabLyrics.setOnClickListener {
            selectTab(false) // Chọn Tab Lời
        }

        // --- XỬ LÝ FAVORITE (Fix vấn đề không tương tác) ---
        btnFavorite.setOnClickListener {
            if (currentSongId != -1L) {
                // 1. Đảo ngược trạng thái hiện tại (Đang thích -> Ghét, đang ghét -> Thích)
                isFavorite = !isFavorite

                // 2. Cập nhật giao diện ngay lập tức
                updateFavoriteIcon()

                // 3. Lưu vào Database
                dbHelper.toggleFavorite(currentSongId, isFavorite)

                Log.d("FAVORITE", "Đã update bài $currentSongId thành favorite=$isFavorite")
            }
        }

        // --- ĐIỀU KHIỂN NHẠC (Dùng chung MediaPlayer) ---
        btnPlay.setOnClickListener {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    it.pause()
                } else {
                    it.start()
                    handler.post(updateRunnable) // Chạy lại update SeekBar
                }
                updatePlayPauseIcon() // Cập nhật icon trên cả 2 màn hình
            }
        }

        // SEEK BAR (Người dùng kéo)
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

    /**
     * Hàm helper để đổi màu tab chuẩn xác
     * @param isCoverSelected true nếu chọn Tab Bìa nhạc, false nếu chọn Lời
     */
    private fun selectTab(isCoverSelected: Boolean) {
        // Lấy màu đậm (chọn) và màu nhạt (không chọn) từ colors.xml
        val colorSelected = ContextCompat.getColor(this, R.color.colorAccent) // Ví dụ: #7f00ff
        val colorNotSelected = ContextCompat.getColor(this, R.color.colorTabUnselected) // Ví dụ: #444444 (màu nền tối)

        if (isCoverSelected) {
            // Hiện ảnh, ẩn lời
            imgCover.visibility = View.VISIBLE
            lyricsLayout.visibility = View.GONE

            // Đổi màu nền nút Tab
            btnTabCover.setBackgroundColor(colorSelected)
            btnTabLyrics.setBackgroundColor(colorNotSelected)
        } else {
            // Ẩn ảnh, hiện lời
            imgCover.visibility = View.GONE
            lyricsLayout.visibility = View.VISIBLE

            // Đổi màu nền nút Tab (Ngược lại)
            btnTabCover.setBackgroundColor(colorNotSelected)
            btnTabLyrics.setBackgroundColor(colorSelected)
        }
    }

    /**
     * Hàm helper cập nhật icon trái tim
     */
    private fun updateFavoriteIcon() {
        if (isFavorite) {
            btnFavorite.setImageResource(R.drawable.ic_favorite) // Hình tim đầy
        } else {
            btnFavorite.setImageResource(R.drawable.ic_favorite_border) // Hình tim viền
        }
    }

    /**
     * Hàm helper cập nhật icon Play/Pause (Đồng bộ cả Mini Player)
     */
    private fun updatePlayPauseIcon() {
        if (mediaPlayer?.isPlaying == true) {
            btnPlay.setImageResource(R.drawable.ic_pause)
        } else {
            btnPlay.setImageResource(R.drawable.ic_play)
        }

        (this.run {
            // Tìm Activity hiện tại đang chạy
            this as? SongDetailActivity
        }?.let { MainActivity.currentPlayingSong?.let {
            }
        })
    }

    private fun formatTime(ms: Int): String {
        val minutes = ms / 1000 / 60
        val seconds = ms / 1000 % 60
        return String.format("%d:%02d", minutes, seconds)
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(updateRunnable)
        // KHÔNG release mediaPlayer ở đây
        mediaPlayer = null
    }
}