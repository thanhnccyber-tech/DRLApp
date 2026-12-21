package com.example.drlapp.ui.admin;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.models.Evidence;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.UiHelper;
import com.google.android.material.button.MaterialButton;

import java.util.List;

// Adapter hiển thị danh sách minh chứng ngoài trường cho Admin
public class EvidenceAdminAdapter extends RecyclerView.Adapter<EvidenceAdminAdapter.ViewHolder> {

    // Interface thao tác xem/duyệt/từ chối minh chứng
    public interface OnEvidenceActionListener {
        void onViewImage(Evidence evidence);
        void onApprove(Evidence evidence);
        void onReject(Evidence evidence);
    }

    // Khai báo biến
    private final List<Evidence> items;
    private final OnEvidenceActionListener listener;

    // Khởi tạo Adapter
    public EvidenceAdminAdapter(List<Evidence> items, OnEvidenceActionListener listener) {
        this.items = items;
        this.listener = listener;
    }

    // Tạo ViewHolder và nạp Layout
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_evidence_admin, parent, false);
        return new ViewHolder(v);
    }

    // Gán dữ liệu lên ViewHolder
    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Evidence e = items.get(position);
        h.tvTitle.setText(safe(e.getTitle()));

        bindPointBadge(h.tvPoints, e);
        h.tvStudent.setText(formatStudentInfo(e));

        if (!TextUtils.isEmpty(e.getDescription())) {
            h.tvDescription.setText(e.getDescription().trim());
            h.tvDescription.setVisibility(View.VISIBLE);
        } else {
            h.tvDescription.setVisibility(View.GONE);
        }

        boolean hasImage = !TextUtils.isEmpty(e.getImageUrl());
        h.btnViewImage.setVisibility(hasImage ? View.VISIBLE : View.GONE);

        // Sự kiện các nút bấm
        h.btnViewImage.setOnClickListener(v -> listener.onViewImage(e));
        h.btnApprove.setOnClickListener(v -> listener.onApprove(e));
        h.btnReject.setOnClickListener(v -> listener.onReject(e));
    }

    // Định dạng nhãn điểm số
    private void bindPointBadge(TextView tv, Evidence e) {
        String type = e.getPointType();
        boolean isDrl = Constants.POINT_TYPE_DRL.equals(type);
        boolean isCtxh = Constants.POINT_TYPE_CTXH.equals(type);

        StringBuilder badge = new StringBuilder();
        if (e.getPoints() > 0) {
            badge.append("+").append(e.getPoints()).append(" ");
        }
        badge.append(!TextUtils.isEmpty(type) ? type : "điểm");
        if (isDrl && !TextUtils.isEmpty(e.getCriterionName())) {
            badge.append(" (").append(e.getCriterionName()).append(")");
        }

        tv.setText(badge.toString());
        if (isDrl) {
            UiHelper.pill(tv, UiHelper.PILL_GREEN);
        } else if (isCtxh) {
            UiHelper.pill(tv, UiHelper.PILL_ORANGE);
        } else {
            UiHelper.pill(tv, UiHelper.PILL_BLUE);
        }
    }

    // Định dạng thông tin sinh viên
    private String formatStudentInfo(Evidence e) {
        boolean hasName = !TextUtils.isEmpty(e.getFullName());
        boolean hasMssv = !TextUtils.isEmpty(e.getStudentId());
        if (hasName && hasMssv) {
            return e.getFullName().trim() + " · MSSV: " + e.getStudentId().trim();
        }
        if (hasName) return e.getFullName().trim();
        if (hasMssv) return "MSSV: " + e.getStudentId().trim();
        return "UID: " + safe(e.getStudentUid());
    }

    // Lấy số lượng phần tử
    @Override
    public int getItemCount() {
        return items.size();
    }

    // Chuỗi an toàn
    private String safe(String s) {
        return (s == null || s.trim().isEmpty()) ? "--" : s.trim();
    }

    // Class ViewHolder
    static class ViewHolder extends RecyclerView.ViewHolder {
        // Khai báo View
        final TextView tvTitle, tvPoints, tvStudent, tvDescription;
        final MaterialButton btnViewImage, btnReject, btnApprove;

        // Ánh xạ View
        ViewHolder(@NonNull View v) {
            super(v);
            tvTitle = v.findViewById(R.id.tvTitle);
            tvPoints = v.findViewById(R.id.tvPoints);
            tvStudent = v.findViewById(R.id.tvStudent);
            tvDescription = v.findViewById(R.id.tvDescription);
            btnViewImage = v.findViewById(R.id.btnViewImage);
            btnReject = v.findViewById(R.id.btnReject);
            btnApprove = v.findViewById(R.id.btnApprove);
        }
    }
}
