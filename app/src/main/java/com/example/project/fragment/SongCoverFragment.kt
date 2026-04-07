package com.example.project.fragment

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import android.widget.ImageView
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.example.project.R
import com.google.android.material.imageview.ShapeableImageView

class SongCoverFragment : Fragment() {

    private var imgCover: ShapeableImageView? = null
    // View chứa tấm ảnh đĩa và kim thực tế bạn đã chuẩn bị
    private var imgVinylPlayer: ImageView? = null

    private var rotateAnimator: ObjectAnimator? = null
    private var lastImagePath: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_song_cover, container, false)

        // Ánh xạ các View từ XML
        imgCover = view.findViewById(R.id.imgCover)
        imgVinylPlayer = view.findViewById(R.id.imgVinylPlayer)

        setupRotation()

        lastImagePath?.let {
            updateCover(it)
        }

        return view
    }

    // Cấu hình bộ xoay nhắm vào imgCover (chỉ ảnh ca sĩ ở trung tâm xoay)
    private fun setupRotation() {
        imgCover?.let {
            rotateAnimator = ObjectAnimator.ofFloat(it, View.ROTATION, 0f, 360f).apply {
                duration = 20000 // 20 giây/vòng (tốc độ chậm rãi nhìn sẽ chill hơn)
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.RESTART
                interpolator = LinearInterpolator()
            }
        }
    }

    // 2. Các hàm điều khiển xoay
    fun startRotate() {
        // Chỉ thực hiện xoay ảnh bìa ở giữa, tấm đĩa thực tế đứng yên
        imgCover?.post {
            rotateAnimator?.let {
                if (it.isPaused) {
                    it.resume()
                } else if (!it.isStarted) {
                    it.start()
                } else if (!it.isRunning) {
                    it.start()
                }
            }
        }
    }

    fun pauseRotate() {
        if (rotateAnimator?.isRunning == true) {
            rotateAnimator?.pause()
        }
    }

    fun resetRotate() {
        rotateAnimator?.let {
            it.cancel()
            // Đưa ảnh bìa về vị trí thẳng đứng (0 độ)
            imgCover?.rotation = 0f
        }
    }

    /**
     * Cập nhật ảnh bìa mới
     */
    fun updateCover(path: String?) {
        lastImagePath = path
        if (imgCover != null && isAdded) {
            Glide.with(this)
                .load(path)
                .placeholder(R.drawable.ic_music)
                .error(R.drawable.ic_music)
                .circleCrop() // Đảm bảo ảnh luôn tròn khít để lọt vào lỗ đĩa
                .into(imgCover!!)
        }
    }

    override fun onResume() {
        super.onResume()
    }

    override fun onDestroyView() {
        // Hủy animator và giải phóng các View để tránh rò rỉ bộ nhớ
        rotateAnimator?.cancel()
        rotateAnimator = null
        imgCover = null
        imgVinylPlayer = null
        super.onDestroyView()
    }
}