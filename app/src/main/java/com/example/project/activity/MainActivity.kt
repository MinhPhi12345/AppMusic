package com.example.project.activity

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.example.project.R

import com.example.project.fragment.HomeFragment
import com.example.project.fragment.SearchFragment
import com.example.project.fragment.LibraryFragment
import com.example.project.fragment.SettingsFragment
import com.example.project.fragment.FavoriteFragment
import com.example.project.fragment.SongsFragment
import com.example.project.fragment.ArtistDetailFragment
import com.example.project.fragment.PlaylistDetailFragment

import com.google.android.material.bottomnavigation.BottomNavigationView
import com.example.project.database.SongDatabaseHelper
import com.example.project.model.Song
import com.example.project.utils.SessionManager

class MainActivity : AppCompatActivity() {

    private lateinit var bottomNav: BottomNavigationView
    private lateinit var miniPlayerLayout: ConstraintLayout
    private lateinit var imgMiniCover: ImageView
    private lateinit var txtMiniTitle: TextView
    private lateinit var txtMiniArtist: TextView
    private lateinit var btnMiniPlayPause: ImageButton
    private lateinit var miniSeekBar: android.widget.SeekBar
    private lateinit var txtMiniCurrentTime: TextView
    private lateinit var btnMiniNext: ImageButton

    private lateinit var dbHelper: SongDatabaseHelper
    private lateinit var sessionManager: SessionManager
    private val handler = Handler(Looper.getMainLooper())
    
    // Quản lý hẹn giờ tắt nhạc toàn cục
    private val sleepTimerHandler = Handler(Looper.getMainLooper())
    private var sleepTimerRunnable: Runnable? = null

    companion object {
        var mediaPlayer: MediaPlayer? = null
        var currentPlayingSong: Song? = null
        var currentSongList: List<Song> = listOf()
        var instance: MainActivity? = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val sharedPreferences = getSharedPreferences("AppPrefs", Context.MODE_PRIVATE)
        val isDarkMode = sharedPreferences.getBoolean("isDarkMode", false)
        AppCompatDelegate.setDefaultNightMode(
            if (isDarkMode) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )

        super.onCreate(savedInstanceState)
        instance = this

        dbHelper = SongDatabaseHelper(this)
        sessionManager = SessionManager(this)

        if (!sessionManager.isLoggedIn()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_main)
        initViews()

        if (savedInstanceState == null) {
            replaceFragment(HomeFragment())
        }

        setupBottomNav()
        setupMiniPlayerEvents()
        updateMiniPlayerUI()
    }

    private fun initViews() {
        try {
            bottomNav = findViewById(R.id.bottom_navigation)
            miniPlayerLayout = findViewById(R.id.mini_player_layout)
            imgMiniCover = findViewById(R.id.imgMiniCover)
            txtMiniTitle = findViewById(R.id.txtMiniTitle)
            txtMiniArtist = findViewById(R.id.txtMiniArtist)
            btnMiniPlayPause = findViewById(R.id.btnMiniPlayPause)
            miniSeekBar = findViewById(R.id.miniSeekBar)
            txtMiniCurrentTime = findViewById(R.id.txtMiniCurrentTime)
            btnMiniNext = findViewById(R.id.btnMiniNext)

            miniSeekBar.setOnTouchListener { _, _ -> true }

            if (currentPlayingSong != null) {
                miniPlayerLayout.visibility = View.VISIBLE
                updateMiniPlayerUI()
                if (mediaPlayer?.isPlaying == true) startSeekBarUpdate()
            }
        } catch (e: Exception) {
            Log.e("INIT_ERROR", "Lỗi ánh xạ View: ${e.message}")
        }
    }

    private val updateSeekBarTask = object : Runnable {
        override fun run() {
            mediaPlayer?.let {
                try {
                    if (it.isPlaying) {
                        miniSeekBar.progress = it.currentPosition
                        txtMiniCurrentTime.text = formatTime(it.currentPosition)
                        handler.postDelayed(this, 1000)
                    }
                } catch (e: Exception) {
                    Log.e("SEEKBAR_ERROR", "Lỗi cập nhật SeekBar: ${e.message}")
                }
            }
        }
    }

    private fun startSeekBarUpdate() {
        handler.removeCallbacks(updateSeekBarTask)
        handler.post(updateSeekBarTask)
    }

    private fun formatTime(ms: Int): String {
        val minutes = (ms / 1000) / 60
        val seconds = (ms / 1000) % 60
        return String.format("%02d:%02d", minutes, seconds)
    }

    fun playSong(song: Song, newList: List<Song>? = null) {
        currentPlayingSong = song
        newList?.let { currentSongList = it }

        val userId = sessionManager.getUserId()
        if (userId != -1) {
            dbHelper.insertRecentlyPlayed(song.id, userId)
        }

        handler.removeCallbacks(updateSeekBarTask)

        try {
            if (mediaPlayer == null) {
                mediaPlayer = MediaPlayer()
            } else {
                mediaPlayer?.stop()
                mediaPlayer?.reset()
            }

            mediaPlayer?.apply {
                setDataSource(song.audioPath)
                prepare()
                start()

                miniSeekBar.max = duration
                miniSeekBar.progress = 0

                setOnCompletionListener { playNextSong() }
            }

            updateMiniPlayerUI()
            startSeekBarUpdate()
            updateSongColorInFragment(song.id)

        } catch (e: Exception) {
            Log.e("PLAY_ERROR", "Lỗi phát nhạc: ${e.message}")
            Toast.makeText(this, "Không thể phát bài hát này", Toast.LENGTH_SHORT).show()
        }
    }

    fun playNextSong() {
        if (currentSongList.isEmpty()) return
        val currentIndex = currentSongList.indexOfFirst { it.id == currentPlayingSong?.id }
        if (currentIndex != -1) {
            val nextIndex = (currentIndex + 1) % currentSongList.size
            playSong(currentSongList[nextIndex])
        }
    }

    fun updateSongColorInFragment(songId: Long) {
        notifyFragmentsUpdate(supportFragmentManager.fragments, songId)
    }

    private fun notifyFragmentsUpdate(fragments: List<Fragment?>, songId: Long) {
        for (fragment in fragments) {
            if (fragment != null && fragment.isAdded && fragment.isVisible) {
                when (fragment) {
                    is HomeFragment -> fragment.updatePlayingSong(songId)
                    is FavoriteFragment -> fragment.updatePlayingSong(songId)
                    is SongsFragment -> fragment.updatePlayingSong(songId)
                    is PlaylistDetailFragment -> fragment.updatePlayingSong(songId)
                    is ArtistDetailFragment -> fragment.updatePlayingSong(songId)
                }

                val childFragments = fragment.childFragmentManager.fragments
                if (childFragments.isNotEmpty()) {
                    notifyFragmentsUpdate(childFragments, songId)
                }
            }
        }
    }

    private fun updateMiniPlayerUI() {
        currentPlayingSong?.let { song ->
            miniPlayerLayout.visibility = View.VISIBLE
            txtMiniTitle.text = song.title
            txtMiniArtist.text = song.artist

            Glide.with(this)
                .load(song.coverPath)
                .placeholder(R.drawable.ic_music)
                .into(imgMiniCover)

            btnMiniPlayPause.setImageResource(
                if (mediaPlayer?.isPlaying == true) R.drawable.ic_pause else R.drawable.ic_play
            )
        }
    }

    private fun setupMiniPlayerEvents() {
        miniPlayerLayout.setOnClickListener {
            val song = currentPlayingSong ?: return@setOnClickListener
            val intent = Intent(this, SongDetailActivity::class.java).apply {
                putExtra("id", song.id)
            }
            startActivity(intent)
            overridePendingTransition(R.anim.slide_in_up, R.anim.no_animation)
        }

        btnMiniPlayPause.setOnClickListener {
            mediaPlayer?.let {
                try {
                    if (it.isPlaying) {
                        it.pause()
                        handler.removeCallbacks(updateSeekBarTask)
                    } else {
                        it.start()
                        startSeekBarUpdate()
                    }
                    updateMiniPlayerUI()
                    currentPlayingSong?.let { song -> updateSongColorInFragment(song.id) }
                } catch (e: Exception) {
                    Log.e("UI_ERROR", "Lỗi nút Play/Pause: ${e.message}")
                }
            }
        }

        btnMiniNext.setOnClickListener { playNextSong() }
    }

    private fun setupBottomNav() {
        bottomNav.setOnItemSelectedListener { item ->
            supportFragmentManager.popBackStack(null, androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE)

            val fragment = when (item.itemId) {
                R.id.nav_home -> HomeFragment()
                R.id.nav_search -> SearchFragment()
                R.id.nav_library -> LibraryFragment()
                R.id.nav_setting -> SettingsFragment()
                else -> HomeFragment()
            }
            replaceFragment(fragment)
            true
        }
    }

    private fun replaceFragment(fragment: Fragment) {
        val tag = fragment.javaClass.simpleName
        supportFragmentManager.beginTransaction()
            .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
            .replace(R.id.fragment_container, fragment, tag)
            .commit()
    }

    fun openPlaylistDetail(playlistId: Long, playlistName: String, isUserPlaylist: Boolean, playlistCoverPath: String?) {
        val fragment = PlaylistDetailFragment().apply {
            arguments = Bundle().apply {
                putLong("playlist_id", playlistId)
                putString("playlist_name", playlistName)
                putBoolean("is_user_playlist", isUserPlaylist)
                putString("playlist_cover_path", playlistCoverPath)
            }
        }
        supportFragmentManager.beginTransaction()
            .setCustomAnimations(R.anim.slide_in_right, R.anim.fade_out, R.anim.fade_in, R.anim.slide_out_right)
            .replace(R.id.fragment_container, fragment)
            .addToBackStack(null)
            .commit()
    }

    fun openArtistDetail(name: String, imagePath: String?) {
        val fragment = ArtistDetailFragment().apply {
            arguments = Bundle().apply {
                putString("artist_name", name)
                putString("artist_image", imagePath)
            }
        }
        supportFragmentManager.beginTransaction()
            .setCustomAnimations(R.anim.slide_in_right, R.anim.fade_out, R.anim.fade_in, R.anim.slide_out_right)
            .replace(R.id.fragment_container, fragment)
            .addToBackStack(null)
            .commit()
    }

    // --- HÀM HẸN GIỜ TOÀN CỤC ---
    fun startSleepTimer(millis: Long) {
        sleepTimerRunnable?.let { sleepTimerHandler.removeCallbacks(it) }
        
        sleepTimerRunnable = Runnable {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    it.pause()
                    updateMiniPlayerUI()
                    currentPlayingSong?.let { song -> updateSongColorInFragment(song.id) }
                    
                    // Thông báo cho SongDetailActivity nếu nó đang mở
                    val currentActivity = (this as? MainActivity)
                    Toast.makeText(applicationContext, "Hẹn giờ: Đã tự động tắt nhạc", Toast.LENGTH_LONG).show()
                }
            }
        }
        
        sleepTimerHandler.postDelayed(sleepTimerRunnable!!, millis)
    }

    override fun onResume() {
        super.onResume()
        updateMiniPlayerUI()
        currentPlayingSong?.let {
            handler.postDelayed({ updateSongColorInFragment(it.id) }, 500)
        }
    }
}
