package com.example.drlapp.ui.admin;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.UiHelper;
import com.google.android.material.button.MaterialButton;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Adapter hiển thị danh sách khiếu nại cho Admin
public class ComplaintAdminAdapter extends RecyclerView.Adapter<ComplaintAdminAdapter.ViewHolder> {

    private static final Pattern CRITERION_CODE_PATTERN = Pattern.compile("TC\\d+", Pattern.CASE_INSENSITIVE);

    // Class đại diện mục khiếu nại
    public static class ComplaintItem {
        public final String id;
        public final String studentUid;
        public final String studentId;
        public final String fullName;
        public final String semesterId;
        public final String targetType;
        public final String targetLabel;
        public final String reason;

        public ComplaintItem(String id, String studentUid, String studentId, String fullName,
                             String semesterId, String targetType, String targetLabel, String reason) {
            this.id = id;
            this.studentUid = studentUid;
            this.studentId = studentId;
            this.fullName = fullName;
            this.semesterId = semesterId;
            this.targetType = targetType;
            this.targetLabel = targetLabel;
            this.reason = reason;
        }
    }

    // Interface thao tác duyệt/từ chối khiếu nại
    public interface OnComplaintActionListener {
        void onAccept(ComplaintItem item);
        void onReject(ComplaintItem item);
    }

    // Khai báo biến
    private final List<ComplaintItem> items;
    private final OnComplaintActionListener listener;

    // Khởi tạo Adapter
    public ComplaintAdminAdapter(List<ComplaintItem> items, OnComplaintActionListener listener) {
        this.items = items;
        this.listener = listener;
    }

    // Tạo ViewHolder và nạp Layout
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_complaint_admin, parent, false);
        return new ViewHolder(v);
    }

    // Gán dữ liệu lên ViewHolder
    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        ComplaintItem item = items.get(position);
        h.tvStudentInfo.setText(formatStudentInfo(item));
        h.tvReason.setText(!TextUtils.isEmpty(item.reason) ? item.reason.trim() : "(Không có nội dung)");

        // Nhãn mục khiếu nại
        String badgeText = formatShortBadge(item);
        if (!TextUtils.isEmpty(badgeText)) {
            h.tvTargetBadge.setText(badgeText);
            h.tvTargetBadge.setVisibility(View.VISIBLE);
            UiHelper.pill(h.tvTargetBadge, "CTXH".equals(badgeText) ? UiHelper.PILL_ORANGE : UiHelper.PILL_BLUE);
        } else {
            h.tvTargetBadge.setVisibility(View.GONE);
        }

        // Sự kiện duyệt và từ chối khiếu nại
        h.btnAccept.setOnClickListener(v -> listener.onAccept(item));
        h.btnReject.setOnClickListener(v -> listener.onReject(item));
    }

    // Định dạng nhãn hiển thị mục khiếu nại ngắn gọn
    private String formatShortBadge(ComplaintItem item) {
        String type = item.targetType != null ? item.targetType.trim().toUpperCase(Locale.ROOT) : "";
        String label = item.targetLabel != null ? item.targetLabel.trim() : "";

        if (Constants.POINT_TYPE_CTXH.equals(type) || label.toUpperCase(Locale.ROOT).startsWith("CTXH")) {
            return "CTXH";
        }
        if (!label.isEmpty()) {
            Matcher matcher = CRITERION_CODE_PATTERN.matcher(label);
            if (matcher.find()) {
                return "ĐRL-" + matcher.group().toUpperCase(Locale.ROOT);
            }
        }
        if (Constants.POINT_TYPE_DRL.equals(type)) {
            return "ĐRL";
        }
        return label;
    }

    // Định dạng chuỗi thông tin sinh viên
    private String formatStudentInfo(ComplaintItem item) {
        boolean hasName = !TextUtils.isEmpty(item.fullName);
        boolean hasMssv = !TextUtils.isEmpty(item.studentId);
        if (hasName && hasMssv) {
            return item.fullName.trim() + " · MSSV: " + item.studentId.trim();
        }
        if (hasName) return item.fullName.trim();
        if (hasMssv) return "MSSV: " + item.studentId.trim();
        return "UID: " + (!TextUtils.isEmpty(item.studentUid) ? item.studentUid : "--");
    }

    // Lấy số lượng phần tử
    @Override
    public int getItemCount() {
        return items.size();
    }

    // Class ViewHolder
    static class ViewHolder extends RecyclerView.ViewHolder {
        // Khai báo View
        final TextView tvStudentInfo, tvTargetBadge, tvReason;
        final MaterialButton btnReject, btnAccept;

        // Ánh xạ View
        ViewHolder(@NonNull View v) {
            super(v);
            tvStudentInfo = v.findViewById(R.id.tvStudentInfo);
            tvTargetBadge = v.findViewById(R.id.tvTargetBadge);
            tvReason = v.findViewById(R.id.tvReason);
            btnReject = v.findViewById(R.id.btnReject);
            btnAccept = v.findViewById(R.id.btnAccept);
        }
    }
}
