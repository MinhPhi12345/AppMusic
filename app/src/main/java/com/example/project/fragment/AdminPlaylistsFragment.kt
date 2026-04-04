package com.example.project.fragment

import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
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

class AdminPlaylistsFragment : Fragment() {

    private lateinit var recyclerPlaylists: RecyclerView
    private lateinit var layoutEmptyPlaylists: LinearLayout
    private lateinit var db: SongDatabaseHelper
    private lateinit var adapter: AdminPlaylistAdapter
    private var currentImageView: ImageView? = null
    private var selectedImageUri: Uri? = null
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
                        loadPlaylists()           // Refresh lại danh sách playlist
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

        allPlaylists = db.getAllPlaylists()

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

        selectedImageUri = null   // reset

        val dialog = PlaylistDialog(
            context = requireContext(),
            isBanner = false, // Mặc định khi tạo mới là chưa check
            onPickImage = { imageView ->

                currentImageView = imageView
                pickImageLauncher.launch("image/*")
            }
        ) { name, _, isBannerChecked ->   // THÊM: Hứng kết quả isBannerChecked từ Dialog

            // NẾU isBannerChecked = true THÌ TYPE = 1 (LÊN BANNER), NGƯỢC LẠI TYPE = 0
            val playlistType = if (isBannerChecked) 1 else 0

            db.insertPlaylist(name, selectedImageUri, type = playlistType)
            loadPlaylists()
        }

        dialog.show()
    }

    private fun showEditDialog(playlist: Playlist) {

        val uri = playlist.coverPath?.let { Uri.fromFile(java.io.File(it)) }

        selectedImageUri = uri   //set sẵn ảnh cũ

        val dialog = PlaylistDialog(
            context = requireContext(),
            isEditMode = true,
            playlistName = playlist.name,
            coverUri = uri,
            isBanner = (playlist.type == 1), // Nếu đang là type 1 thì tự động check cái hộp
            onPickImage = { imageView ->

                currentImageView = imageView
                pickImageLauncher.launch("image/*")
            }
        ) { name, _, isBannerChecked ->  // THÊM: Hứng kết quả isBannerChecked từ Dialog

            // 1. Cập nhật Tên và Ảnh bìa
            db.updatePlaylist(
                playlist.id,
                name,
                selectedImageUri
            )

            // 2. Cập nhật trạng thái Banner (Type) bằng hàm mới tạo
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
        db.insertPlaylist(name, uri, type = 1)
        loadPlaylists()
    }
}