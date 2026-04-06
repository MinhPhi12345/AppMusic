package com.example.project.fragment

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.project.R
import com.example.project.activity.MainActivity
import com.example.project.adapter.PlaylistAdapter
import com.example.project.adapter.SuggestedPlaylistAdapter
import com.example.project.database.SongDatabaseHelper
import com.example.project.databinding.FragmentPlaylistBinding
import androidx.activity.result.contract.ActivityResultContracts

class PlaylistFragment : Fragment() {

    private var _binding: FragmentPlaylistBinding? = null
    private val binding get() = _binding!!
    private lateinit var dbHelper: SongDatabaseHelper
    private var selectedCoverUri: Uri? = null
    private var dialogPreviewImg: ImageView? = null

    // Biến lưu trữ ID người dùng hiện tại
    private var currentUserId: Int = -1

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            selectedCoverUri = it
            dialogPreviewImg?.setImageURI(it)
            Toast.makeText(requireContext(), "Đã chọn ảnh thành công", Toast.LENGTH_SHORT).show()
        }
    }

    private lateinit var userPlaylistAdapter: PlaylistAdapter
    private lateinit var suggestedPlaylistAdapter: SuggestedPlaylistAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPlaylistBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        dbHelper = SongDatabaseHelper(requireContext())

        // Lấy User ID từ SharedPreferences (đã lưu ở LoginActivity)
        val sharedPref = requireActivity().getSharedPreferences("UserSession", Context.MODE_PRIVATE)
        currentUserId = sharedPref.getInt("user_id", -1)

        initAdapters()
        setupRecyclerViews()
        loadData()
    }

    private fun initAdapters() {
        userPlaylistAdapter = PlaylistAdapter(
            playlists = mutableListOf(),
            onCreateClick = { showCreatePlaylistDialog() },
            onPlaylistClick = { playlist ->
                (requireActivity() as? MainActivity)?.openPlaylistDetail(
                    playlist.id, playlist.name, true, playlist.coverPath
                )
            }
        )

        suggestedPlaylistAdapter = SuggestedPlaylistAdapter(
            playlists = mutableListOf(),
            onClick = { playlist ->
                (requireActivity() as? MainActivity)?.openPlaylistDetail(
                    playlist.id, playlist.name, false, playlist.coverPath
                )
            }
        )
    }

    private fun setupRecyclerViews() {
        binding.recyclerUserPlaylists.apply {
            layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
            adapter = userPlaylistAdapter
        }

        binding.recyclerSuggested.apply {
            layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
            adapter = suggestedPlaylistAdapter
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPlaylists()
    }

    private fun showCreatePlaylistDialog() {
        val dialog = android.app.Dialog(requireContext())
        dialog.setContentView(R.layout.dialog_playlist)

        dialog.window?.apply {
            setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT)
            setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
        }

        val etName = dialog.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etPlaylistName)
        val btnChooseImg = dialog.findViewById<android.widget.Button>(R.id.btnChoosePlaylistImage)
        val btnSave = dialog.findViewById<android.widget.Button>(R.id.btnSave)
        val btnCancel = dialog.findViewById<android.widget.Button>(R.id.btnCancel)
        val imgCover = dialog.findViewById<ImageView>(R.id.imgPlaylistCover)

        dialogPreviewImg = imgCover
        selectedCoverUri = null

        btnChooseImg.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        btnSave.setOnClickListener {
            val name = etName.text.toString().trim()
            if (name.isEmpty()) {
                etName.error = "Vui lòng nhập tên playlist"
                return@setOnClickListener
            }

            // SỬA LỖI: Truyền thêm currentUserId vào để lưu playlist cho đúng User
            if (currentUserId != -1) {
                val successId = dbHelper.insertPlaylist(name, currentUserId, selectedCoverUri, 0)

                if (successId != -1L) {
                    refreshPlaylists()
                    dialog.dismiss()
                    Toast.makeText(requireContext(), "Đã tạo playlist $name", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(requireContext(), "Lỗi khi tạo playlist", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(requireContext(), "Lỗi: Không tìm thấy User ID!", Toast.LENGTH_SHORT).show()
            }
        }

        btnCancel.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private fun loadData() {
        if (currentUserId == -1) return

        // SỬA LỖI: Gọi hàm getAllPlaylists có tham số userId để lọc
        val all = dbHelper.getAllPlaylists(currentUserId)

        val userList = all.filter { it.type == 0 }
        val suggestedList = all.filter { it.type == 1 }

        userPlaylistAdapter.updateData(userList)
        suggestedPlaylistAdapter.updateData(suggestedList)

        android.util.Log.d("DEBUG_DATA", "User ID: $currentUserId, Playlists count: ${userList.size}")
    }

    private fun refreshPlaylists() {
        loadData()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}