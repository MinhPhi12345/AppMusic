package com.example.project.fragment

import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.project.R
import com.example.project.adapter.AdminPlaylistAdapter
import com.example.project.database.SongDatabaseHelper
import com.example.project.dialog.ManagePlaylistSongsDialog
import com.example.project.dialog.PlaylistDialog
import com.example.project.model.Playlist
import java.io.File

class AdminPlaylistsFragment : Fragment() {

    private lateinit var recyclerPlaylists: RecyclerView
    private lateinit var layoutEmptyPlaylists: LinearLayout
    private lateinit var db: SongDatabaseHelper
    private lateinit var adapter: AdminPlaylistAdapter
    private var currentImageView: ImageView? = null
    private var selectedImageUri: Uri? = null

    // Admin mặc định có ID là 1 (theo logic cập nhật DB của chúng ta)
    private val ADMIN_ID = 1

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            selectedImageUri = it
            currentImageView?.setImageURI(it)
        }
    }

    fun openAddPlaylistDialog() {
        showAddDialog()
    }

    private var allPlaylists: List<Playlist> = listOf()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_admin_playlists, container, false)
        recyclerPlaylists = view.findViewById(R.id.recyclerPlaylists)
        layoutEmptyPlaylists = view.findViewById(R.id.layoutEmptyPlaylists)
        db = SongDatabaseHelper(requireContext())

        setupRecycler()
        loadPlaylists()
        return view
    }

    private fun setupRecycler() {
        adapter = AdminPlaylistAdapter(
            onManageSongs = { playlist ->
                Log.d("DEBUG", "CLICK MANAGE: ${playlist.name}")
                ManagePlaylistSongsDialog(
                    playlist.id,
                    playlist.name,
                    onDataChanged = {
                        loadPlaylists()
                    }
                ).show(requireActivity().supportFragmentManager, "ManagePlaylistSongs")
            },
            onEdit = { playlist ->
                showEditDialog(playlist)
            },
            onDelete = { playlist ->
                db.deletePlaylist(playlist.id)
                loadPlaylists()
            }
        )
        recyclerPlaylists.layoutManager = LinearLayoutManager(requireContext())
        recyclerPlaylists.adapter = adapter
    }

    private fun loadPlaylists() {
        // ĐÃ SỬA: Truyền ADMIN_ID vào để thỏa mãn hàm getAllPlaylists(userId: Int)
        allPlaylists = db.getAllPlaylists(ADMIN_ID)

        adapter.submitList(allPlaylists)

        if (allPlaylists.isEmpty()) {
            layoutEmptyPlaylists.visibility = View.VISIBLE
            recyclerPlaylists.visibility = View.GONE
        } else {
            layoutEmptyPlaylists.visibility = View.GONE
            recyclerPlaylists.visibility = View.VISIBLE
        }
    }

    private fun showAddDialog() {
        selectedImageUri = null
        val dialog = PlaylistDialog(
            context = requireContext(),
            isBanner = false,
            onPickImage = { imageView ->
                currentImageView = imageView
                pickImageLauncher.launch("image/*")
            }
        ) { name, _, isBannerChecked ->
            val playlistType = if (isBannerChecked) 1 else 0

            // ĐÃ SỬA: Truyền đúng thứ tự: (name, userId, coverUri, type)
            val successId = db.insertPlaylist(name, ADMIN_ID, selectedImageUri, playlistType)

            if (successId != -1L) {
                loadPlaylists()
                Toast.makeText(requireContext(), "Đã thêm playlist hệ thống", Toast.LENGTH_SHORT).show()
            }
        }
        dialog.show()
    }

    private fun showEditDialog(playlist: Playlist) {
        val uri = playlist.coverPath?.let { Uri.fromFile(File(it)) }
        selectedImageUri = uri

        val dialog = PlaylistDialog(
            context = requireContext(),
            isEditMode = true,
            playlistName = playlist.name,
            coverUri = uri,
            isBanner = (playlist.type == 1),
            onPickImage = { imageView ->
                currentImageView = imageView
                pickImageLauncher.launch("image/*")
            }
        ) { name, _, isBannerChecked ->
            // Cập nhật thông tin cơ bản
            db.updatePlaylist(playlist.id, name, selectedImageUri)

            // Cập nhật loại playlist (Banner hay User)
            db.setPlaylistBannerStatus(playlist.id, isBannerChecked)

            loadPlaylists()
        }
        dialog.show()
    }

    fun filterPlaylists(query: String) {
        val filtered = if (query.isEmpty()) {
            allPlaylists
        } else {
            allPlaylists.filter {
                it.name.contains(query, true)
            }
        }
        adapter.submitList(filtered)
    }

    fun addPlaylist(name: String, uri: Uri?) {
        // ĐÃ SỬA: Truyền đúng thứ tự tham số cho insertPlaylist
        db.insertPlaylist(name, ADMIN_ID, uri, 1) // 1 là TYPE_SUGGESTED
        loadPlaylists()
    }
}