package com.example.project.activity

import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.viewpager2.widget.ViewPager2
import com.example.project.R
import com.example.project.adapter.SongDetailPagerAdapter
import com.example.project.database.SongDatabaseHelper
import com.example.project.model.Song

class SongDetailActivity : AppCompatActivity() {

    private lateinit var tvTitle: TextView
    private lateinit var tvArtist: TextView
    private lateinit var btnPlay: ImageView
    private lateinit var btnBack: ImageView
    private lateinit var btnFavorite: ImageView
    private lateinit var btnTabCover: Button
    private lateinit var btnTabLyrics: Button
    private lateinit var seekBar: SeekBar
    private lateinit var tvCurrentTime: TextView
    private lateinit var tvDuration: TextView
    private lateinit var btnNext: ImageView
    private lateinit var btnPrev: ImageView

    private lateinit var viewPagerDetail: ViewPager2
    private lateinit var pagerAdapter: SongDetailPagerAdapter

    private var mediaPlayer: MediaPlayer? = null
    private lateinit var dbHelper: SongDatabaseHelper
    private var currentSongId: Long = -1
    private var isFavorite: Boolean = false

    private var currentSongList: List<Song> = listOf()
    private var currentIndex: Int = -1

    private val handler = Handler(Looper.getMainLooper())

    // --- 1. Cập nhật real-time: Giảm xuống 300ms để mượt mà hơn ---
    private val updateRunnable = object : Runnable {
        override fun run() {
            mediaPlayer?.let {
                try {
                    if (it.isPlaying) {
                        val currentPos = it.currentPosition
                        seekBar.progress = currentPos
                        tvCurrentTime.text = formatTime(currentPos)

                        // Gửi thời gian sang Fragment để đổi màu chữ Vàng
                        pagerAdapter.lyricsFragment.updateCurrentTime(currentPos.toLong())
                    }
                } catch (e: Exception) {}
                handler.postDelayed(this, 300)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_song_detail)

        dbHelper = SongDatabaseHelper(this)
        initViews()
        setupViewPager()

        // Đảm bảo Fragment không bị hủy khi vuốt qua lại, giúp đĩa nhạc xoay liên tục
        viewPagerDetail.offscreenPageLimit = 1

        currentSongId = intent.getLongExtra("id", -1)
        currentSongList = MainActivity.currentSongList
        currentIndex = currentSongList.indexOfFirst { it.id == currentSongId }

        displaySongInfo()
        mediaPlayer = MainActivity.mediaPlayer
        setupMediaPlayerUI()
        setupListeners()
    }

    private fun initViews() {
        tvTitle = findViewById(R.id.tvTitle)
        tvArtist = findViewById(R.id.tvArtist)
        btnPlay = findViewById(R.id.btnPlay)
        btnBack = findViewById(R.id.btnBack)
        btnFavorite = findViewById(R.id.btnFavorite)
        btnTabCover = findViewById(R.id.btnCover)
        btnTabLyrics = findViewById(R.id.btnLyrics)
        seekBar = findViewById(R.id.seekBar)
        tvCurrentTime = findViewById(R.id.tvCurrentTime)
        tvDuration = findViewById(R.id.tvDuration)
        btnNext = findViewById(R.id.btnNext)
        btnPrev = findViewById(R.id.btnPrev)
        viewPagerDetail = findViewById(R.id.viewPagerDetail)
    }

    private fun setupViewPager() {
        pagerAdapter = SongDetailPagerAdapter(this)
        viewPagerDetail.adapter = pagerAdapter

        viewPagerDetail.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                updateTabUI(position == 0)
            }
        })
    }

    private fun displaySongInfo() {
        if (currentIndex == -1 || currentSongList.isEmpty()) return
        val currentSong = currentSongList[currentIndex]

        val updatedSong = dbHelper.getSongById(currentSong.id) ?: currentSong
        currentSongId = updatedSong.id

        tvTitle.text = updatedSong.title
        tvArtist.text = updatedSong.artist

        // Đợi Fragment sẵn sàng rồi mới nạp dữ liệu (Tránh lỗi không hiện lời)
        viewPagerDetail.post {
            pagerAdapter.coverFragment.updateCover(updatedSong.coverPath)
            pagerAdapter.lyricsFragment.updateLyrics(updatedSong.lyrics)

            // Ép đĩa nhạc xoay đúng trạng thái ngay khi nạp thông tin bài hát
            mediaPlayer?.let {
                if (it.isPlaying) pagerAdapter.coverFragment.startRotate()
                else pagerAdapter.coverFragment.pauseRotate()
            }
        }

        isFavorite = dbHelper.isSongFavorite(currentSongId)
        updateFavoriteIcon()
    }

    private fun setupMediaPlayerUI() {
        mediaPlayer?.let {
            try {
                seekBar.max = it.duration
                tvDuration.text = formatTime(it.duration)
                updatePlayPauseIcon()

                // Sử dụng post để đảm bảo Fragment đã tạo xong view trước khi gọi xoay
                viewPagerDetail.post {
                    if (it.isPlaying) pagerAdapter.coverFragment.startRotate()
                    else pagerAdapter.coverFragment.pauseRotate()
                }

                handler.post(updateRunnable)
                it.setOnCompletionListener { playNextSong() }
            } catch (e: Exception) {}
        }
    }

    private fun setupListeners() {
        btnBack.setOnClickListener { finish() }

        btnTabCover.setOnClickListener { viewPagerDetail.currentItem = 0 }
        btnTabLyrics.setOnClickListener { viewPagerDetail.currentItem = 1 }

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
                    pagerAdapter.coverFragment.pauseRotate()
                } else {
                    it.start()
                    pagerAdapter.coverFragment.startRotate()
                }
                updatePlayPauseIcon()
            }
        }

        btnNext.setOnClickListener { playNextSong() }
        btnPrev.setOnClickListener { playPreviousSong() }

        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(p0: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    mediaPlayer?.seekTo(progress)
                    tvCurrentTime.text = formatTime(progress)
                    // Cập nhật lời nhạc ngay lập tức khi kéo SeekBar
                    pagerAdapter.lyricsFragment.updateCurrentTime(progress.toLong())
                }
            }
            override fun onStartTrackingTouch(p0: SeekBar?) {}
            override fun onStopTrackingTouch(p0: SeekBar?) {}
        })
    }

    private fun updateTabUI(isCoverSelected: Boolean) {
        val colorSelected = ContextCompat.getColor(this, R.color.colorAccent)
        val colorNotSelected = ContextCompat.getColor(this, R.color.colorTabUnselected)
        btnTabCover.setBackgroundColor(if (isCoverSelected) colorSelected else colorNotSelected)
        btnTabLyrics.setBackgroundColor(if (isCoverSelected) colorNotSelected else colorSelected)
    }

    private fun playNextSong() {
        currentIndex = (currentIndex + 1) % currentSongList.size
        startNewSong()
    }

    private fun playPreviousSong() {
        currentIndex = if (currentIndex <= 0) currentSongList.size - 1 else currentIndex - 1
        startNewSong()
    }

    private fun startNewSong() {
        handler.removeCallbacks(updateRunnable)

        // Reset lời bài hát cũ trước khi sang bài mới
        pagerAdapter.lyricsFragment.updateLyrics("")

        val nextSong = currentSongList[currentIndex]
        (MainActivity.instance as? MainActivity)?.playSong(nextSong)

        displaySongInfo()
        pagerAdapter.coverFragment.resetRotate()

        handler.postDelayed({
            mediaPlayer = MainActivity.mediaPlayer
            setupMediaPlayerUI()
        }, 600)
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
    }
}