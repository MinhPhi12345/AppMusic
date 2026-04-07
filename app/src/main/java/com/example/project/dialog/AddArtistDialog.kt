package com.example.project.dialog

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Bundle
import android.view.*
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.DialogFragment
import com.example.project.R
import com.google.android.material.button.MaterialButton
import com.google.android.material.imageview.ShapeableImageView

class AddArtistDialog(private val onArtistAdded: (String, Uri?) -> Unit) : DialogFragment() {

    private lateinit var imgPreview: ShapeableImageView
    private lateinit var edtName: EditText
    private var selectedImageUri: Uri? = null

    // Sửa lỗi Inflate bằng cách thiết lập Style cho Dialog ngay từ khi khởi tạo
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Sử dụng style mặc định của Dialog để tránh xung đột ColorStateList
        setStyle(STYLE_NORMAL, com.google.android.material.R.style.Theme_Material3_Light_Dialog)
    }

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            selectedImageUri = it
            imgPreview.setImageURI(it)
            imgPreview.setPadding(0, 0, 0, 0)
            imgPreview.scaleType = ImageView.ScaleType.CENTER_CROP
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.dialog_add_artist, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        imgPreview = view.findViewById(R.id.imgArtistPreview)
        edtName = view.findViewById(R.id.edtArtistName)

        imgPreview.setOnClickListener { pickImageLauncher.launch("image/*") }

        val btnChooseImage = view.findViewById<MaterialButton>(R.id.btnChooseImage)
        val btnCancel = view.findViewById<MaterialButton>(R.id.btnCancel)
        val btnCreate = view.findViewById<MaterialButton>(R.id.btnCreate)

        btnChooseImage.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        btnCancel.setOnClickListener {
            dismiss()
        }

        btnCreate.setOnClickListener {
            val name = edtName.text.toString().trim()

            if (name.isEmpty()) {
                edtName.error = "Vui lòng nhập tên nghệ sĩ"
                return@setOnClickListener
            }

            if (selectedImageUri == null) {
                Toast.makeText(requireContext(), "Vui lòng chọn ảnh đại diện!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            onArtistAdded(name, selectedImageUri)
            dismiss()
        }
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.apply {
            // Đảm bảo Dialog chiếm đúng chiều rộng màn hình
            setLayout(
                (resources.displayMetrics.widthPixels * 0.9).toInt(), // Chiếm 90% chiều rộng màn hình
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            // QUAN TRỌNG: Làm trong suốt phần nền của Window để hiện màu của file XML (màu tím)
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setDimAmount(0.5f)
        }
    }
}