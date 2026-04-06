package com.example.project.dialog

import android.content.Context
import android.net.Uri
import android.view.LayoutInflater
import android.widget.*
import com.example.project.R
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch

class PlaylistDialog(
    private val context: Context,
    private val isEditMode: Boolean = false,
    private val playlistName: String? = null,
    private val coverUri: Uri? = null,
    private val isBanner: Boolean = false,
    private val onPickImage: (ImageView) -> Unit,
    private val onSave: (String, Uri?, Boolean) -> Unit
) {

    fun show() {
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_playlist, null)

        val etName = view.findViewById<EditText>(R.id.etPlaylistName)
        val imgCover = view.findViewById<ImageView>(R.id.imgPlaylistCover)
        val cardCover = view.findViewById<MaterialCardView>(R.id.cardPlaylistCover) // Bấm vào Card để chọn ảnh
        val btnSave = view.findViewById<MaterialButton>(R.id.btnSave)
        val btnCancel = view.findViewById<MaterialButton>(R.id.btnCancel)
        val tvTitle = view.findViewById<TextView>(R.id.tvTitle)
        val tvSubtitle = view.findViewById<TextView>(R.id.tvSubtitle)

        // Dùng MaterialSwitch thay vì CheckBox
        val switchBanner = view.findViewById<MaterialSwitch>(R.id.switchBanner)

        if (isEditMode) {
            tvTitle.text = "Chỉnh sửa Playlist"
            tvSubtitle.text = "Cập nhật thông tin và ảnh bìa"
            btnSave.text = "Cập nhật"
        }

        etName.setText(playlistName ?: "")
        switchBanner.isChecked = isBanner

        // Load ảnh cũ
        coverUri?.let { imgCover.setImageURI(it) }

        // Bấm vào vùng CardView chứa ảnh để mở thư viện
        cardCover.setOnClickListener { onPickImage(imgCover) }

        val builder = MaterialAlertDialogBuilder(context)
            .setView(view)
            .setCancelable(false)

        val dialog = builder.create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        btnSave.setOnClickListener {
            val name = etName.text.toString().trim()
            if (name.isEmpty()) {
                etName.error = "Vui lòng nhập tên Playlist"
                return@setOnClickListener
            }

            onSave(name, null, switchBanner.isChecked)
            dialog.dismiss()
        }

        btnCancel.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }
}