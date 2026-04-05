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
        // Nạp layout fragment_song_cover (Lưu ý: Bạn cần tạo file xml này)
        val view = inflater.inflate(R.layout.fragment_song_cover, container, false)
        imgCover = view.findViewById(R.id.imgCover)

        setupRotation()

        // Nếu có ảnh đang chờ (do update trước khi view tạo xong), load luôn
        lastImagePath?.let {
            updateCover(it)
        }

        return view
    }

    // 1. Cấu hình bộ xoay 360 độ
    private fun setupRotation() {
        imgCover?.let {
            rotateAnimator = ObjectAnimator.ofFloat(it, "rotation", 0f, 360f).apply {
                duration = 15000 // 15 giây/vòng
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.RESTART
                interpolator = LinearInterpolator()
            }
        }
    }

    // 2. Các hàm điều khiển xoay (Gọi từ SongDetailActivity)
    fun startRotate() {
        if (rotateAnimator?.isPaused == true) {
            rotateAnimator?.resume()
        } else if (rotateAnimator?.isStarted == false) {
            rotateAnimator?.start()
        }
    }

    fun pauseRotate() {
        rotateAnimator?.pause()
    }

    fun resetRotate() {
        rotateAnimator?.end()
        rotateAnimator?.start()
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
                .into(imgCover!!)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        rotateAnimator?.cancel()
        imgCover = null // Tránh leak memory
    }
}