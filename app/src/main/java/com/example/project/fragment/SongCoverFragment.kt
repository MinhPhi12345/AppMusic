package com.example.project.fragment

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.example.project.R
import com.google.android.material.imageview.ShapeableImageView

class SongCoverFragment : Fragment() {

    private var imgCover: ShapeableImageView? = null
    private var rotateAnimator: ObjectAnimator? = null
    private var lastImagePath: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_song_cover, container, false)
        imgCover = view.findViewById(R.id.imgCover)

        setupRotation()

        lastImagePath?.let {
            updateCover(it)
        }

        return view
    }

    // 1. Cấu hình bộ xoay 360 độ
    private fun setupRotation() {
        imgCover?.let {
            rotateAnimator = ObjectAnimator.ofFloat(it, View.ROTATION, 0f, 360f).apply {
                duration = 15000 // 15 giây/vòng
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.RESTART
                interpolator = LinearInterpolator()
            }
        }
    }

    // 2. Các hàm điều khiển xoay (Gọi từ SongDetailActivity)
    fun startRotate() {
        // Sử dụng post để đảm bảo View đã sẵn sàng hiển thị trước khi chạy hiệu ứng
        imgCover?.post {
            rotateAnimator?.let {
                if (it.isPaused) {
                    it.resume()
                } else if (!it.isStarted) {
                    it.start()
                } else if (!it.isRunning) {
                    // Đảm bảo nếu đã start nhưng bị đứng thì sẽ chạy lại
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
            imgCover?.rotation = 0f // Đưa đĩa về vị trí thẳng đứng (0 độ)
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
                .circleCrop() // Luôn giữ ảnh tròn để xoay đẹp
                .into(imgCover!!)
        }
    }

    // Tự động kiểm tra và xoay lại khi quay lại Fragment (tránh lỗi đứng hình khi chuyển tab)
    override fun onResume() {
        super.onResume()
        // Bạn có thể thêm logic kiểm tra MediaPlayer.isPlaying tại đây nếu cần thiết
    }

    override fun onDestroyView() {
        rotateAnimator?.cancel()
        rotateAnimator = null
        imgCover = null
        super.onDestroyView()
    }
}