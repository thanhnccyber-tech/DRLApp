package com.example.drlapp.ui.admin;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.google.android.material.button.MaterialButton;

import java.util.List;

public class ComplaintAdminAdapter extends RecyclerView.Adapter<ComplaintAdminAdapter.ViewHolder> {

    public static class ComplaintItem {
        public final String id;
        public final String studentUid;
        public final String semesterId;
        public final String reason;

        public ComplaintItem(String id, String studentUid, String semesterId, String reason) {
            this.id = id;
            this.studentUid = studentUid;
            this.semesterId = semesterId;
            this.reason = reason;
        }
    }

    public interface OnComplaintActionListener {
        void onAccept(ComplaintItem item);
        void onReject(ComplaintItem item);
    }

    private final List<ComplaintItem> items;
    private final OnComplaintActionListener listener;

    public ComplaintAdminAdapter(List<ComplaintItem> items, OnComplaintActionListener listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_complaint_admin, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        ComplaintItem item = items.get(position);
        h.tvStudentInfo.setText("Sinh viên (UID): " + (item.studentUid != null ? item.studentUid : "--"));
        h.tvReason.setText(item.reason != null && !item.reason.isEmpty() ? item.reason : "(Không có nội dung)");

        h.btnAccept.setOnClickListener(v -> listener.onAccept(item));
        h.btnReject.setOnClickListener(v -> listener.onReject(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvStudentInfo, tvReason;
        final MaterialButton btnReject, btnAccept;

        ViewHolder(@NonNull View v) {
            super(v);
            tvStudentInfo = v.findViewById(R.id.tvStudentInfo);
            tvReason = v.findViewById(R.id.tvReason);
            btnReject = v.findViewById(R.id.btnReject);
            btnAccept = v.findViewById(R.id.btnAccept);
        }
    }
}