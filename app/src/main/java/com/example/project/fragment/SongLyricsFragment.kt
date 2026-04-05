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

    // Biến tạm để lưu lời nhạc nếu Activity gọi hàm trước khi Fragment tạo xong View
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
            itemAnimator = null // Tắt animation để cuộn mượt hơn và không bị nháy
        }

        // Kiểm tra nếu có lời nhạc đang chờ thì nạp ngay
        pendingRawLyrics?.let {
            updateLyrics(it)
            pendingRawLyrics = null
        }

        return view
    }

    fun updateLyrics(rawLyrics: String?) {
        // CHỐT CHẶN 1: Nếu Adapter chưa init, lưu vào biến tạm và thoát để tránh Crash
        if (!::lyricsAdapter.isInitialized) {
            pendingRawLyrics = rawLyrics
            return
        }

        lyricLines.clear()
        currentHighlightIndex = -1

        if (rawLyrics.isNullOrBlank()) {
            lyricsAdapter.setData(emptyList())
            return
        }

        // Xử lý tách dòng lời nhạc (định dạng mm:ss | nội dung)
        rawLyrics.split("\n").forEach { line ->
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
                } catch (e: Exception) {
                    // Bỏ qua dòng lỗi định dạng
                }
            }
        }

        // Nếu không có định dạng thời gian, hiện toàn bộ văn bản ở giây thứ 0
        if (lyricLines.isEmpty()) {
            lyricLines.add(LyricLine(0, rawLyrics))
        }

        lyricsAdapter.setData(lyricLines)
    }

    fun updateCurrentTime(currentMs: Long) {
        // CHỐT CHẶN 2: Kiểm tra an toàn trước khi xử lý cuộn
        if (!::lyricsAdapter.isInitialized || lyricLines.isEmpty()) return

        val index = lyricLines.indexOfLast { currentMs >= it.timeMs }

        if (index != -1 && index != currentHighlightIndex) {
            currentHighlightIndex = index
            lyricsAdapter.highlightLine(index)

            // Logic cuộn dòng đang hát vào giữa màn hình
            val smoothScroller = object : LinearSmoothScroller(context) {
                override fun getVerticalSnapPreference(): Int = SNAP_TO_START
                override fun calculateDtToFit(viewStart: Int, viewEnd: Int, boxStart: Int, boxEnd: Int, snapPreference: Int): Int {
                    return (boxStart + (boxEnd - boxStart) / 2) - (viewStart + (viewEnd - viewStart) / 2)
                }
            }
            smoothScroller.targetPosition = index
            rvLyrics.layoutManager?.startSmoothScroll(smoothScroller)
        }
    }
}