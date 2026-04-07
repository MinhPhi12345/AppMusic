package com.example.project.fragment

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.project.activity.MainActivity
import com.example.project.adapter.SongAdapter
import com.example.project.database.SongDatabaseHelper
import com.example.project.databinding.FragmentSongsBinding

class SongsFragment : Fragment() {

    private var _binding: FragmentSongsBinding? = null
    private val binding get() = _binding!!

    private lateinit var dbHelper: SongDatabaseHelper
    private lateinit var songAdapter: SongAdapter

    // Biến lưu trạng thái sắp xếp (Mặc định: Mới nhất)
    private var isSortByNewest = true

    // THÊM BIẾN NÀY: Lưu trạng thái trộn bài (Mặc định: Tắt)
    private var isShuffleEnabled = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSongsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = SongDatabaseHelper(requireContext())

        val currentThemeColor = Color.parseColor("#5E35B1")

        songAdapter = SongAdapter(
            primaryColor = currentThemeColor,
            showNumber = false,
            isPlaylistView = true,
            onSongClick = { song ->
                val allSongs = songAdapter.currentList
                MainActivity.instance?.playSong(song, allSongs)
            },
            onMoreClick = { song, anchorView ->
                showSongMenu(song, anchorView)
            }
        )

        binding.recyclerSongs.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = songAdapter
            setHasFixedSize(true)
        }

        setupHeaderActions() // Khởi tạo các sự kiện click cho Header
        refreshSongList()    // Tải dữ liệu lần đầu
    }

    private fun showSongMenu(song: com.example.project.model.Song, anchor: View) {
        val popup = androidx.appcompat.widget.PopupMenu(requireContext(), anchor)

        // Thêm các mục vào menu
        popup.menu.add("Thêm vào danh sách phát")
        popup.menu.add(if (song.isFavorite) "Xóa khỏi yêu thích" else "Thêm vào yêu thích")

        // Xử lý sự kiện khi bấm vào từng mục
        popup.setOnMenuItemClickListener { item ->
            when (item.title) {
                "Thêm vào danh sách phát" -> {
                    // Nếu bạn đã có màn hình chọn Playlist thì gọi ở đây, tạm thời mình để Toast
                    Toast.makeText(requireContext(), "Chức năng đang phát triển", Toast.LENGTH_SHORT).show()
                    true
                }
                "Thêm vào yêu thích", "Xóa khỏi yêu thích" -> {
                    // Đảo ngược trạng thái trái tim trong DB
                    dbHelper.toggleFavorite(song.id, !song.isFavorite)

                    // Cập nhật lại giao diện ngay lập tức
                    refreshSongList()

                    val msg = if (!song.isFavorite) "Đã thêm vào yêu thích" else "Đã xóa khỏi yêu thích"
                    Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                    true
                }
                else -> false
            }
        }
        // Hiển thị menu
        popup.show()
    }

    // --- HÀM CẬP NHẬT MÀU NÚT TRỘN BÀI ---
    private fun updateShuffleIcon() {
        val color = if (isShuffleEnabled) {
            Color.parseColor("#7A5CFF") // Màu tím khi BẬT
        } else {
            Color.parseColor("#888888") // Màu xám khi TẮT
        }
        binding.btnShuffleSongs.setColorFilter(color)
    }

    // --- HÀM THIẾT LẬP CÁC NÚT BẤM TRÊN HEADER ---
    private fun setupHeaderActions() {
        // Cập nhật màu nút Shuffle lúc mới mở tab (Mặc định là Tắt/Màu xám)
        updateShuffleIcon()

        // 1. Nút Phát tất cả
        binding.btnPlayAllSongs.setOnClickListener {
            val currentList = songAdapter.currentList
            if (currentList.isNotEmpty()) {
                MainActivity.instance?.playSong(currentList[0], currentList)
                Toast.makeText(requireContext(), "Đang phát tất cả bài hát", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(requireContext(), "Chưa có bài hát nào", Toast.LENGTH_SHORT).show()
            }
        }

        // 2. Nút Trộn bài (Shuffle) - ĐÃ CẬP NHẬT
        binding.btnShuffleSongs.setOnClickListener {
            val currentList = songAdapter.currentList
            if (currentList.isNotEmpty()) {
                // Đảo ngược trạng thái Bật/Tắt
                isShuffleEnabled = !isShuffleEnabled

                // Gọi hàm đổi màu ngay lập tức
                updateShuffleIcon()

                if (isShuffleEnabled) {
                    // Nếu BẬT: Lấy danh sách, trộn ngẫu nhiên và phát
                    val shuffledList = currentList.shuffled()
                    MainActivity.instance?.playSong(shuffledList[0], shuffledList)
                    Toast.makeText(requireContext(), "Bật phát ngẫu nhiên", Toast.LENGTH_SHORT).show()
                } else {
                    // Nếu TẮT: Chỉ hiện thông báo (nhạc vẫn tiếp tục phát bài hiện tại)
                    Toast.makeText(requireContext(), "Tắt phát ngẫu nhiên", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(requireContext(), "Chưa có bài hát nào", Toast.LENGTH_SHORT).show()
            }
        }

        // 3. Nút Sắp xếp
        binding.btnSortSongs.setOnClickListener {
            isSortByNewest = !isSortByNewest // Đảo ngược trạng thái

            // Đổi chữ hiển thị
            binding.tvSortMode.text = if (isSortByNewest) "Mới nhất" else "A-Z"

            // Tải lại danh sách
            refreshSongList()
        }
    }

    // --- HÀM TẢI VÀ XỬ LÝ DỮ LIỆU ---
    private fun refreshSongList() {
        var songList = dbHelper.getAllSongs()

        // Cập nhật thống kê số lượng bài hát lên giao diện
        binding.tvTotalSongsCount.text = "${songList.size} bài hát"

        // Xử lý sắp xếp trên RAM (Không cần gọi lại SQL)
        if (!isSortByNewest) {
            songList = songList.sortedBy { it.title.lowercase() } // Xếp A-Z, không phân biệt hoa thường
        }

        songAdapter.submitList(songList)
    }

    // Hàm đổi màu bài hát đang phát (Gọi từ MainActivity)
    fun updatePlayingSong(songId: Long) {
        if (::songAdapter.isInitialized) {
            songAdapter.setPlayingSongId(songId)
            view?.post {
                songAdapter.notifyDataSetChanged()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshSongList()

        MainActivity.currentPlayingSong?.let { song ->
            if (::songAdapter.isInitialized) {
                songAdapter.setPlayingSongId(song.id)
                songAdapter.notifyDataSetChanged()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}