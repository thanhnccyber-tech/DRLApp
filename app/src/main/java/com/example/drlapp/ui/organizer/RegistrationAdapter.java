package com.example.drlapp.ui.organizer;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.models.EventRegistration;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.UiHelper;

import java.util.List;

// Adapter hiển thị danh sách sinh viên đăng ký/tham gia sự kiện
public class RegistrationAdapter extends RecyclerView.Adapter<RegistrationAdapter.ViewHolder> {

    // Khai báo biến
    private final List<EventRegistration> list;

    // Khởi tạo Adapter
    public RegistrationAdapter(List<EventRegistration> list) {
        this.list = list;
    }

    // Tạo ViewHolder và nạp Layout
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_registration, parent, false);
        return new ViewHolder(view);
    }

    // Gán dữ liệu lên ViewHolder
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        EventRegistration reg = list.get(position);

        // Họ tên và thông tin sinh viên
        holder.tvName.setText(reg.getFullName() != null ? reg.getFullName() : "--");
        holder.tvInfo.setText("MSSV: " + safe(reg.getStudentId()) + " • Lớp: " + safe(reg.getClassName()));

        // Trạng thái điểm danh
        if (Constants.REG_STATUS_ATTENDED.equals(reg.getStatus())) {
            holder.tvStatus.setText("Đã điểm danh");
            UiHelper.pill(holder.tvStatus, UiHelper.PILL_GREEN);
        } else {
            holder.tvStatus.setText("Đã đăng ký");
            holder.tvStatus.setBackgroundResource(R.drawable.bg_pill_blue_light);
            holder.tvStatus.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_link));
        }
    }

    // Lấy số lượng phần tử
    @Override
    public int getItemCount() {
        return list.size();
    }

    // Hàm bổ trợ xử lý chuỗi rỗng
    private String safe(String s) {
        return (s == null || s.isEmpty()) ? "--" : s;
    }

    // Class ViewHolder
    static class ViewHolder extends RecyclerView.ViewHolder {
        // Khai báo View
        final TextView tvName, tvInfo, tvStatus;

        // Ánh xạ View từ layout
        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvStudentName);
            tvInfo = itemView.findViewById(R.id.tvStudentInfo);
            tvStatus = itemView.findViewById(R.id.tvRegStatus);
        }
    }
}
