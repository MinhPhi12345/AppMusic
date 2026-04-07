package com.example.project.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.project.R
import com.example.project.adapter.ArtistRequestAdapter
import com.example.project.database.UserDatabaseHelper
import com.example.project.model.ArtistRequest
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class AdminArtistRequestsFragment : Fragment() {

    private lateinit var rvRequests: RecyclerView
    private lateinit var layoutEmpty: LinearLayout

    private lateinit var userDbHelper: UserDatabaseHelper
    private var requestAdapter: ArtistRequestAdapter? = null
    private var requestList: List<ArtistRequest> = listOf()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_artist_requests, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Ánh xạ View
        rvRequests = view.findViewById(R.id.rvRequests)
        layoutEmpty = view.findViewById(R.id.layoutEmpty)

        // Khởi tạo Database và RecyclerView
        userDbHelper = UserDatabaseHelper(requireContext())
        rvRequests.layoutManager = LinearLayoutManager(requireContext())

        // Tải dữ liệu lần đầu
        loadRequests()
    }

    private fun loadRequests() {
        requestList = userDbHelper.getPendingRequests()

        if (requestList.isEmpty()) {
            layoutEmpty.visibility = View.VISIBLE
            rvRequests.visibility = View.GONE
        } else {
            layoutEmpty.visibility = View.GONE
            rvRequests.visibility = View.VISIBLE

            if (requestAdapter == null) {
                requestAdapter = ArtistRequestAdapter(
                    requestList,
                    onApproveClick = { request -> handleApproveClick(request) },
                    onRejectClick = { request -> handleRejectClick(request) }
                )
                rvRequests.adapter = requestAdapter
            } else {
                requestAdapter?.updateData(requestList)
            }
        }
    }

    private fun handleApproveClick(request: ArtistRequest) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Xác nhận duyệt")
            .setMessage("Bạn có chắc chắn muốn cấp quyền Artist cho tài khoản ${request.username}?")
            .setPositiveButton("Duyệt") { dialog, _ ->
                val isSuccess = userDbHelper.approveRequest(request.requestId, request.userId)
                if (isSuccess) {
                    Toast.makeText(requireContext(), "Đã duyệt ${request.username} thành Artist!", Toast.LENGTH_SHORT).show()
                    loadRequests()
                } else {
                    Toast.makeText(requireContext(), "Có lỗi xảy ra!", Toast.LENGTH_SHORT).show()
                }
                dialog.dismiss()
            }
            .setNegativeButton("Hủy") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun handleRejectClick(request: ArtistRequest) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Từ chối yêu cầu")
            .setMessage("Bạn sẽ từ chối đơn đăng ký của ${request.username}?")
            .setPositiveButton("Từ chối") { dialog, _ ->
                val isSuccess = userDbHelper.rejectRequest(request.requestId)
                if (isSuccess) {
                    Toast.makeText(requireContext(), "Đã từ chối yêu cầu", Toast.LENGTH_SHORT).show()
                    loadRequests()
                } else {
                    Toast.makeText(requireContext(), "Có lỗi xảy ra!", Toast.LENGTH_SHORT).show()
                }
                dialog.dismiss()
            }
            .setNegativeButton("Hủy") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    override fun onResume() {
        super.onResume()
        loadRequests()
    }

    // HÀM TÌM KIẾM DÀNH CHO ADMIN ACTIVITY GỌI
    fun filterRequests(query: String) {
        requestAdapter?.filter(query)

        // Cập nhật lại UI nếu tìm không thấy ai
        if (requestAdapter?.itemCount == 0 && query.isNotEmpty()) {
            layoutEmpty.visibility = View.VISIBLE
            rvRequests.visibility = View.GONE
        } else if (requestAdapter?.itemCount ?: 0 > 0) {
            layoutEmpty.visibility = View.GONE
            rvRequests.visibility = View.VISIBLE
        }
    }
}