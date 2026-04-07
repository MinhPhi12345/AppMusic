package com.example.project.activity

import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.example.project.R
import com.example.project.adapter.SongDetailPagerAdapter
import com.example.project.database.SongDatabaseHelper
import com.example.project.model.Song
import com.example.project.utils.SessionManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import java.util.Calendar
import com.bumptech.glide.Glide
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


class SongDetailActivity : AppCompatActivity() {

    private lateinit var tvTitle: TextView
    private lateinit var tvArtist: TextView
    private lateinit var btnPlay: ImageView
    private lateinit var btnBack: ImageView
    private lateinit var btnFavorite: ImageView
    private lateinit var btnMore: ImageView
    private lateinit var btnTabCover: Button
    private lateinit var btnTabLyrics: Button
    private lateinit var seekBar: SeekBar
    private lateinit var tvCurrentTime: TextView
    private lateinit var tvDuration: TextView
    private lateinit var btnNext: ImageView
    private lateinit var btnPrev: ImageView

    // ĐÃ THÊM: Ánh xạ nút Shuffle và Repeat
    private lateinit var btnShuffle: ImageView
    private lateinit var btnRepeat: ImageView

    private lateinit var viewPagerDetail: ViewPager2
    private lateinit var pagerAdapter: SongDetailPagerAdapter

    private var mediaPlayer: MediaPlayer? = null
    private lateinit var dbHelper: SongDatabaseHelper
    private lateinit var sessionManager: SessionManager
    private var currentSongId: Long = -1
    private var isFavorite: Boolean = false

    // Quản lý danh sách phát
    private var originalSongList: List<Song> = listOf() // Danh sách gốc
    private var currentSongList: List<Song> = listOf()  // Danh sách đang phát (có thể bị xáo trộn)
    private var currentIndex: Int = -1

    // Trạng thái phát nhạc
    private var isShuffleEnabled: Boolean = false
    private var repeatMode: Int = REPEAT_ALL // 0: Lặp tất cả, 1: Lặp 1 bài, 2: Tắt lặp

    companion object {
        const val REPEAT_ALL = 0
        const val REPEAT_ONE = 1
        const val REPEAT_OFF = 2
    }

    private val handler = Handler(Looper.getMainLooper())
    private var sleepTimerHandler = Handler(Looper.getMainLooper())
    private var sleepTimerRunnable: Runnable? = null

    private val updateRunnable = object : Runnable {
        override fun run() {
            mediaPlayer?.let {
                try {
                    if (it.isPlaying) {
                        val currentPos = it.currentPosition
                        seekBar.progress = currentPos
                        tvCurrentTime.text = formatTime(currentPos)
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
        sessionManager = SessionManager(this)
        initViews()
        setupViewPager()

        viewPagerDetail.offscreenPageLimit = 1

        currentSongId = intent.getLongExtra("id", -1)

        // Lưu lại danh sách gốc để dùng khi tắt Shuffle
        originalSongList = MainActivity.currentSongList
        currentSongList = originalSongList
        currentIndex = currentSongList.indexOfFirst { it.id == currentSongId }

        // Mặc định load trạng thái từ UI
        updateShuffleIcon()
        updateRepeatIcon()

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
        btnMore = findViewById(R.id.btnMore)
        btnTabCover = findViewById(R.id.btnCover)
        btnTabLyrics = findViewById(R.id.btnLyrics)
        seekBar = findViewById(R.id.seekBar)
        tvCurrentTime = findViewById(R.id.tvCurrentTime)
        tvDuration = findViewById(R.id.tvDuration)
        btnNext = findViewById(R.id.btnNext)
        btnPrev = findViewById(R.id.btnPrev)
        viewPagerDetail = findViewById(R.id.viewPagerDetail)

        // Khởi tạo view cho 2 nút mới
        btnShuffle = findViewById(R.id.btnShuffle)
        btnRepeat = findViewById(R.id.btnRepeat)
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

        viewPagerDetail.post {
            pagerAdapter.coverFragment.updateCover(updatedSong.coverPath)
            pagerAdapter.lyricsFragment.updateLyrics(updatedSong.lyrics)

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

                viewPagerDetail.post {
                    if (it.isPlaying) pagerAdapter.coverFragment.startRotate()
                    else pagerAdapter.coverFragment.pauseRotate()
                }

                handler.post(updateRunnable)

                //Xử lý sự kiện khi bài hát kết thúc dựa vào Repeat Mode
                it.setOnCompletionListener {
                    handleSongCompletion()
                }
            } catch (e: Exception) {}
        }
    }

    private fun setupListeners() {
        btnBack.setOnClickListener { finish() }

        btnTabCover.setOnClickListener { viewPagerDetail.currentItem = 0 }
        btnTabLyrics.setOnClickListener { viewPagerDetail.currentItem = 1 }

        btnFavorite.setOnClickListener { toggleFavorite() }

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

        btnMore.setOnClickListener { showMoreOptions() }

        // --- XỬ LÝ NÚT SHUFFLE ---
        btnShuffle.setOnClickListener {
            isShuffleEnabled = !isShuffleEnabled
            if (isShuffleEnabled) {
                // Kích hoạt Shuffle: Xáo trộn danh sách nhưng giữ nguyên bài đang phát ở vị trí hiện tại
                val currentSong = currentSongList[currentIndex]
                val shuffledList = originalSongList.toMutableList()
                shuffledList.remove(currentSong)
                shuffledList.shuffle()

                currentSongList = listOf(currentSong) + shuffledList
                currentIndex = 0 // Bài đang phát chuyển lên vị trí đầu
                Toast.makeText(this, "Bật phát ngẫu nhiên", Toast.LENGTH_SHORT).show()
            } else {
                // Tắt Shuffle: Quay về danh sách gốc, tìm lại vị trí bài đang phát
                val currentSong = currentSongList[currentIndex]
                currentSongList = originalSongList
                currentIndex = currentSongList.indexOfFirst { it.id == currentSong.id }
                Toast.makeText(this, "Tắt phát ngẫu nhiên", Toast.LENGTH_SHORT).show()
            }
            updateShuffleIcon()
        }

        // --- XỬ LÝ NÚT REPEAT ---
        btnRepeat.setOnClickListener {
            repeatMode = (repeatMode + 1) % 3
            updateRepeatIcon()
            when (repeatMode) {
                REPEAT_ALL -> Toast.makeText(this, "Lặp lại toàn bộ danh sách", Toast.LENGTH_SHORT).show()
                REPEAT_ONE -> Toast.makeText(this, "Lặp lại bài hát này", Toast.LENGTH_SHORT).show()
                REPEAT_OFF -> Toast.makeText(this, "Tắt lặp lại", Toast.LENGTH_SHORT).show()
            }
        }

        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(p0: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    mediaPlayer?.seekTo(progress)
                    tvCurrentTime.text = formatTime(progress)
                    pagerAdapter.lyricsFragment.updateCurrentTime(progress.toLong())
                }
            }
            override fun onStartTrackingTouch(p0: SeekBar?) {}
            override fun onStopTrackingTouch(p0: SeekBar?) {}
        })
    }

    private fun toggleFavorite() {
        if (currentSongId != -1L) {
            isFavorite = !isFavorite
            updateFavoriteIcon()
            dbHelper.toggleFavorite(currentSongId, isFavorite)
            val msg = if (isFavorite) "Đã thêm vào yêu thích" else "Đã xóa khỏi yêu thích"
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }
    }

    private fun showMoreOptions() {
        val bottomSheetDialog = BottomSheetDialog(this, R.style.CustomBottomSheetDialog)
        val view = layoutInflater.inflate(R.layout.layout_song_options_bottom_sheet, null)

        val currentSong = currentSongList[currentIndex]
        val imgSong = view.findViewById<ImageView>(R.id.imgSongDetail)
        val tvSongName = view.findViewById<TextView>(R.id.tvSongNameDetail)
        val tvArtistName = view.findViewById<TextView>(R.id.tvArtistDetail)

        tvSongName.text = currentSong.title
        tvArtistName.text = currentSong.artist

        val coverSource: Any = if (!currentSong.coverPath.isNullOrEmpty()) {
            val file = File(currentSong.coverPath)
            if (file.exists()) file else R.drawable.ic_music
        } else {
            R.drawable.ic_music
        }

        Glide.with(this)
            .load(coverSource)
            .placeholder(R.drawable.ic_music)
            .centerCrop()
            .into(imgSong)

        val btnAddToPlaylist = view.findViewById<LinearLayout>(R.id.btnAddToPlaylist)
        val btnToggleFavorite = view.findViewById<LinearLayout>(R.id.btnToggleFavorite)
        val btnSleepTimer = view.findViewById<LinearLayout>(R.id.btnSleepTimer)
        val btnShare = view.findViewById<LinearLayout>(R.id.btnShare)

        val imgFav = view.findViewById<ImageView>(R.id.imgFavoriteOption)
        val tvFav = view.findViewById<TextView>(R.id.tvFavoriteOption)

        if (isFavorite) {
            imgFav.setImageResource(R.drawable.ic_favorite)
            tvFav.text = "Xóa khỏi yêu thích"
        } else {
            imgFav.setImageResource(R.drawable.ic_favorite_border)
            tvFav.text = "Thêm vào yêu thích"
        }

        btnAddToPlaylist.setOnClickListener {
            bottomSheetDialog.dismiss()
            showAddToPlaylistDialog()
        }

        btnToggleFavorite.setOnClickListener {
            bottomSheetDialog.dismiss()
            toggleFavorite()
        }

        btnSleepTimer.setOnClickListener {
            bottomSheetDialog.dismiss()
            showSleepTimerDialog()
        }

        btnShare.setOnClickListener {
            bottomSheetDialog.dismiss()
            shareSong()
        }

        bottomSheetDialog.setContentView(view)
        bottomSheetDialog.show()
    }

    private fun showAddToPlaylistDialog() {
        val userId = sessionManager.getUserId()
        val playlists = dbHelper.getUserPlaylists(userId)

        if (playlists.isEmpty()) {
            Toast.makeText(this, "Bạn chưa có playlist nào!", Toast.LENGTH_SHORT).show()
            return
        }

        val bottomSheetDialog = BottomSheetDialog(this, R.style.CustomBottomSheetDialog)
        val view = layoutInflater.inflate(R.layout.layout_add_to_playlist_bottom_sheet, null)
        val rcvPlaylists = view.findViewById<RecyclerView>(R.id.rcvPlaylists)

        val adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                val v = LayoutInflater.from(parent.context).inflate(R.layout.item_playlist_horizontal, parent, false)
                return object : RecyclerView.ViewHolder(v) {}
            }

            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                val playlist = playlists[position]
                val img = holder.itemView.findViewById<ImageView>(R.id.imgPlaylist)
                val name = holder.itemView.findViewById<TextView>(R.id.txtPlaylistName)
                val count = holder.itemView.findViewById<TextView>(R.id.txtSubtitle)
                val createdAt = holder.itemView.findViewById<TextView>(R.id.txtCreatedAt)

                name.text = playlist.name
                count.text = "${playlist.songCount} bài hát"
                name.setTextColor(Color.WHITE)

                // Định dạng thời gian thực: Ngày và Giờ
                val sdf = SimpleDateFormat("HH:mm dd/MM", Locale.getDefault())
                createdAt?.text = sdf.format(Date(playlist.createdAt))

                Glide.with(this@SongDetailActivity)
                    .load(playlist.coverPath)
                    .placeholder(R.drawable.ic_music)
                    .centerCrop()
                    .into(img)

                holder.itemView.setOnClickListener {
                    if (dbHelper.addSongToPlaylist(playlist.id, currentSongId)) {
                        Toast.makeText(this@SongDetailActivity, "Đã thêm vào ${playlist.name}", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this@SongDetailActivity, "Bài hát đã có trong playlist này", Toast.LENGTH_SHORT).show()
                    }
                    bottomSheetDialog.dismiss()
                }
            }

            override fun getItemCount() = playlists.size
        }

        rcvPlaylists.layoutManager = LinearLayoutManager(this)
        rcvPlaylists.adapter = adapter

        bottomSheetDialog.setContentView(view)
        bottomSheetDialog.show()
    }

    private fun showSleepTimerDialog() {
        val dialog = Dialog(this)
        val view = layoutInflater.inflate(R.layout.dialog_sleep_timer, null)
        dialog.setContentView(view)

        val timePicker = view.findViewById<TimePicker>(R.id.timePicker)
        val btnCancel = view.findViewById<Button>(R.id.btnCancel)
        val btnSet = view.findViewById<Button>(R.id.btnSetTimer)

        timePicker.setIs24HourView(true)

        btnCancel.setOnClickListener { dialog.dismiss() }

        btnSet.setOnClickListener {
            val targetHour = timePicker.hour
            val targetMinute = timePicker.minute

            val calendar = Calendar.getInstance()
            val nowMillis = calendar.timeInMillis

            calendar.set(Calendar.HOUR_OF_DAY, targetHour)
            calendar.set(Calendar.MINUTE, targetMinute)
            calendar.set(Calendar.SECOND, 0)
            calendar.set(Calendar.MILLISECOND, 0)

            if (calendar.timeInMillis <= nowMillis) {
                calendar.add(Calendar.DAY_OF_YEAR, 1)
            }

            val diffMillis = calendar.timeInMillis - nowMillis

            startSleepTimer(diffMillis)

            val displayHour = if (targetHour < 10) "0$targetHour" else "$targetHour"
            val displayMinute = if (targetMinute < 10) "0$targetMinute" else "$targetMinute"
            Toast.makeText(this, "Hẹn giờ: Nhạc sẽ tắt vào lúc $displayHour:$displayMinute", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun startSleepTimer(millis: Long) {
        sleepTimerRunnable?.let { sleepTimerHandler.removeCallbacks(it) }

        sleepTimerRunnable = Runnable {
            MainActivity.mediaPlayer?.let {
                if (it.isPlaying) {
                    it.pause()
                    if (!isFinishing && !isDestroyed) {
                        updatePlayPauseIcon()
                        pagerAdapter.coverFragment.pauseRotate()
                    }
                    Toast.makeText(applicationContext, "Hẹn giờ: Đã tự động tắt nhạc", Toast.LENGTH_LONG).show()
                }
            }
        }

        sleepTimerHandler.postDelayed(sleepTimerRunnable!!, millis)
    }

    private fun shareSong() {
        val currentSong = currentSongList[currentIndex]
        val shareIntent = Intent().apply {
            action = Intent.ACTION_SEND
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "Nghe bài hát ${currentSong.title} của ${currentSong.artist} trên NhacPri!")
        }
        startActivity(Intent.createChooser(shareIntent, "Chia sẻ bài hát qua"))
    }

    private fun updateTabUI(isCoverSelected: Boolean) {
        val colorSelected = ContextCompat.getColor(this, R.color.colorAccent)
        val colorNotSelected = ContextCompat.getColor(this, R.color.colorTabUnselected)
        btnTabCover.setBackgroundColor(if (isCoverSelected) colorSelected else colorNotSelected)
        btnTabLyrics.setBackgroundColor(if (isCoverSelected) colorNotSelected else colorSelected)
    }

    private fun handleSongCompletion() {
        when (repeatMode) {
            REPEAT_ONE -> {
                // Lặp 1 bài: Phát lại đúng bài hiện tại
                startNewSong()
            }
            REPEAT_ALL -> {
                // Lặp danh sách: Chuyển bài tiếp theo
                playNextSong()
            }
            REPEAT_OFF -> {
                // Tắt lặp: Nếu là bài cuối cùng thì dừng nhạc, ngược lại chuyển bài
                if (currentIndex == currentSongList.size - 1) {
                    mediaPlayer?.seekTo(0)
                    mediaPlayer?.pause()
                    updatePlayPauseIcon()
                    pagerAdapter.coverFragment.pauseRotate()
                } else {
                    playNextSong()
                }
            }
        }
    }

    private fun playNextSong() {
        if (currentSongList.isEmpty()) return
        currentIndex = (currentIndex + 1) % currentSongList.size
        startNewSong()
    }

    private fun playPreviousSong() {
        if (currentSongList.isEmpty()) return
        // Nếu bài hát đã phát được hơn 3 giây, nút Prev sẽ phát lại từ đầu thay vì lùi bài
        if ((mediaPlayer?.currentPosition ?: 0) > 3000) {
            mediaPlayer?.seekTo(0)
            return
        }
        currentIndex = if (currentIndex <= 0) currentSongList.size - 1 else currentIndex - 1
        startNewSong()
    }

    private fun startNewSong() {
        handler.removeCallbacks(updateRunnable)
        pagerAdapter.lyricsFragment.updateLyrics("")

        val nextSong = currentSongList[currentIndex]

        // Truyền luôn danh sách hiện tại (đã trộn hoặc chưa) sang MainActivity
        (MainActivity.instance as? MainActivity)?.playSong(nextSong, currentSongList)

        displaySongInfo()
        pagerAdapter.coverFragment.resetRotate()

        handler.postDelayed({
            mediaPlayer = MainActivity.mediaPlayer
            setupMediaPlayerUI()
        }, 600)
    }

    private fun updateShuffleIcon() {
        // Nếu bật Shuffle: Icon đổi màu tím, Nếu tắt: Icon mờ đi
        val color = if (isShuffleEnabled) Color.parseColor("#7A5CFF") else Color.parseColor("#888888")
        btnShuffle.setColorFilter(color)
    }

    private fun updateRepeatIcon() {
        when (repeatMode) {
            REPEAT_ALL -> {
                // Lặp tất cả: Icon sáng màu tím
                btnRepeat.setImageResource(R.drawable.ic_repeat)
                btnRepeat.setColorFilter(Color.parseColor("#7A5CFF"))
                btnRepeat.alpha = 1.0f
            }
            REPEAT_ONE -> {
                // Lặp 1 bài: Icon sáng màu tím, có số 1
                btnRepeat.setImageResource(R.drawable.ic_repeat_one)
                btnRepeat.setColorFilter(Color.parseColor("#7A5CFF"))
                btnRepeat.alpha = 1.0f
            }
            REPEAT_OFF -> {
                // Tắt lặp: Icon mờ
                btnRepeat.setImageResource(R.drawable.ic_repeat)
                btnRepeat.setColorFilter(Color.parseColor("#888888"))
                btnRepeat.alpha = 0.5f
            }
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
    }
}
