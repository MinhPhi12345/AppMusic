package com.example.project.dialog

import android.content.Context
import android.net.Uri
import android.view.LayoutInflater
import android.widget.*
import com.example.project.R
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class PlaylistDialog(
    private val context: Context,
    private val isEditMode: Boolean = false,
    private val playlistName: String? = null,
    private val coverUri: Uri? = null,
    private val isBanner: Boolean = false, // THÊM: Truyền trạng thái banner cũ vào (nếu đang edit)
    private val onPickImage: (ImageView) -> Unit,
    private val onSave: (String, Uri?, Boolean) -> Unit // THÊM: Truyền kết quả Checkbox về (Boolean)
) {

    fun show() {

        val view = LayoutInflater.from(context).inflate(R.layout.dialog_playlist, null)

        val etName = view.findViewById<EditText>(R.id.etPlaylistName)
        val imgCover = view.findViewById<ImageView>(R.id.imgPlaylistCover)
        val btnChoose = view.findViewById<Button>(R.id.btnChoosePlaylistImage)
        val btnSave = view.findViewById<Button>(R.id.btnSave)
        val btnCancel = view.findViewById<Button>(R.id.btnCancel)
        val tvTitle = view.findViewById<TextView>(R.id.tvTitle)
        val tvSubtitle = view.findViewById<TextView>(R.id.tvSubtitle)

        // THÊM: Ánh xạ CheckBox
        val cbBanner = view.findViewById<CheckBox>(R.id.cbBanner)

        // Title
        if (isEditMode) {
            tvTitle.text = "Chỉnh sửa playlist"
            tvSubtitle.text = "Cập nhật thông tin playlist"
            btnSave.text = "Cập nhật"
        }

        etName.setText(playlistName ?: "")
        cbBanner.isChecked = isBanner // Đánh dấu sẵn nếu playlist này đang ở trên banner

        // Load ảnh cũ
        coverUri?.let {
            imgCover.setImageURI(it)
        }

        // Click chọn ảnh
        val imagePickerListener = { onPickImage(imgCover) }
        imgCover.setOnClickListener { imagePickerListener() }
        btnChoose.setOnClickListener { imagePickerListener() }

        // 1. Khởi tạo builder của Material
        val builder = MaterialAlertDialogBuilder(context)
            .setView(view)
            .setCancelable(false)

        val dialog = builder.create()

        // 2. Tùy chỉnh màu nền cho Dialog (vì bạn dùng background đen #0F0F0F trong XML)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        btnSave.setOnClickListener {
            val name = etName.text.toString().trim()
            if (name.isEmpty()) {
                etName.error = "Nhập tên playlist"
                return@setOnClickListener
            }

            // THÊM: Gửi kèm trạng thái cbBanner.isChecked về nơi gọi Dialog
            onSave(name, null, cbBanner.isChecked)
            dialog.dismiss()
        }

        btnCancel.setOnClickListener { dialog.dismiss() }

        dialog.show()
    }
}