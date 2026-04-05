package com.example.project.activity

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.example.project.R
import com.example.project.database.SongDatabaseHelper
import com.example.project.model.Song
import com.google.android.material.imageview.ShapeableImageView

class SongDetailActivity : AppCompatActivity() {

    private lateinit var imgCover: ShapeableImageView // Đã đổi sang ShapeableImageView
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

    // Biến điều khiển xoay đĩa
    private var rotateAnimator: ObjectAnimator? = null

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
                handler.postDelayed(this, 1000)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_song_detail)

        dbHelper = SongDatabaseHelper(this)
        initViews()
        setupRotationAnimation() // Khởi tạo animator

        currentSongId = intent.getLongExtra("id", -1)
        currentSongList = MainActivity.currentSongList
        currentIndex = currentSongList.indexOfFirst { it.id == currentSongId }

        displaySongInfo()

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

    // Thiết lập hiệu ứng xoay 360 độ
    private fun setupRotationAnimation() {
        rotateAnimator = ObjectAnimator.ofFloat(imgCover, "rotation", 0f, 360f).apply {
            duration = 15000 // 15 giây một vòng (tốc độ đĩa nhạc vừa phải)
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.RESTART
            interpolator = LinearInterpolator() // Xoay đều không ngắt quãng
        }
    }

    private fun startRotation() {
        if (rotateAnimator?.isPaused == true) {
            rotateAnimator?.resume()
        } else if (rotateAnimator?.isStarted == false) {
            rotateAnimator?.start()
        }
    }

    private fun pauseRotation() {
        rotateAnimator?.pause()
    }

    private fun resetRotation() {
        rotateAnimator?.end() // Kết thúc và về 0
        rotateAnimator?.start() // Bắt đầu lại từ đầu cho bài mới
    }

    private fun displaySongInfo() {
        if (currentIndex == -1 || currentSongList.isEmpty()) return

        val currentSong = currentSongList[currentIndex]
        currentSongId = currentSong.id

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

                // Kiểm tra nếu đang phát thì cho xoay ngay
                if (it.isPlaying) {
                    startRotation()
                } else {
                    pauseRotation()
                }

                handler.removeCallbacks(updateRunnable)
                handler.post(updateRunnable)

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
                if (it.isPlaying) {
                    it.pause()
                    pauseRotation() // Dừng xoay
                } else {
                    it.start()
                    startRotation() // Xoay tiếp
                }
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
        handler.removeCallbacks(updateRunnable)
        val nextSong = currentSongList[currentIndex]
        (MainActivity.instance as? MainActivity)?.playSong(nextSong)

        displaySongInfo()
        resetRotation() // Reset đĩa về 0 khi qua bài mới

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
        rotateAnimator?.cancel() // Hủy animator để tránh leak memory
        mediaPlayer = null
    }
}