package com.example.project.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.LinearSmoothScroller
import androidx.recyclerview.widget.RecyclerView
import com.example.project.R
import com.example.project.adapter.LyricsAdapter
import com.example.project.model.LyricLine

class SongLyricsFragment : Fragment() {

    private lateinit var rvLyrics: RecyclerView
    private lateinit var lyricsAdapter: LyricsAdapter
    private var lyricLines = mutableListOf<LyricLine>()
    private var currentHighlightIndex = -1

    // Biến tạm để lưu lời nhạc nếu Fragment chưa kịp tạo View
    private var pendingRawLyrics: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_song_lyrics, container, false)

        rvLyrics = view.findViewById(R.id.rvLyrics)
        lyricsAdapter = LyricsAdapter()

        rvLyrics.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = lyricsAdapter
            itemAnimator = null
        }

        // Nếu có lời bài hát đang chờ, xử lý ngay sau khi view sẵn sàng
        pendingRawLyrics?.let {
            updateLyrics(it)
            pendingRawLyrics = null
        }

        return view
    }

    fun updateLyrics(rawLyrics: String?) {
        // Kiểm tra nếu view chưa khởi tạo thì lưu vào biến tạm để tránh Crash
        if (!::rvLyrics.isInitialized) {
            pendingRawLyrics = rawLyrics
            return
        }

        lyricLines.clear()
        currentHighlightIndex = -1

        rawLyrics?.split("\n")?.forEach { line ->
            if (line.contains("|")) {
                val parts = line.split("|")
                try {
                    val timeParts = parts[0].trim().split(":")
                    if (timeParts.size >= 2) {
                        val minutes = timeParts[0].toLong()
                        val seconds = timeParts[1].toLong()
                        val timeMs = (minutes * 60 + seconds) * 1000
                        lyricLines.add(LyricLine(timeMs, parts[1].trim()))
                    }
                } catch (e: Exception) { }
            }
        }

        if (lyricLines.isEmpty() && !rawLyrics.isNullOrBlank()) {
            lyricLines.add(LyricLine(0, rawLyrics))
        }

        lyricsAdapter.setData(lyricLines)
    }

    fun updateCurrentTime(currentMs: Long) {
        // Kiểm tra xem rvLyrics đã được init chưa để tránh crash
        if (!::rvLyrics.isInitialized || lyricLines.isEmpty()) return

        val index = lyricLines.indexOfLast { currentMs >= it.timeMs }

        if (index != -1 && index != currentHighlightIndex) {
            currentHighlightIndex = index
            lyricsAdapter.highlightLine(index)

            val smoothScroller = object : LinearSmoothScroller(context) {
                override fun getVerticalSnapPreference(): Int = SNAP_TO_START
                override fun calculateDtToFit(viewStart: Int, viewEnd: Int, boxStart: Int, boxEnd: Int, snapPreference: Int): Int {
                    // Đưa dòng đang hát vào chính giữa màn hình
                    return (boxStart + (boxEnd - boxStart) / 2) - (viewStart + (viewEnd - viewStart) / 2)
                }
            }
            smoothScroller.targetPosition = index
            rvLyrics.layoutManager?.startSmoothScroll(smoothScroller)
        }
    }
}