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

public class RegistrationAdapter extends RecyclerView.Adapter<RegistrationAdapter.ViewHolder> {

    private final List<EventRegistration> list;

    public RegistrationAdapter(List<EventRegistration> list) {
        this.list = list;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_registration, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        EventRegistration reg = list.get(position);
        holder.tvName.setText(reg.getFullName() != null ? reg.getFullName() : "--");
        holder.tvInfo.setText("MSSV: " + safe(reg.getStudentId()) + " • Lớp: " + safe(reg.getClassName()));

        if (Constants.REG_STATUS_ATTENDED.equals(reg.getStatus())) {
            holder.tvStatus.setText("Đã điểm danh");
            UiHelper.pill(holder.tvStatus, UiHelper.PILL_GREEN);
        } else {
            holder.tvStatus.setText("Đã đăng ký");
            holder.tvStatus.setBackgroundResource(R.drawable.bg_pill_blue_light);
            holder.tvStatus.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_link));
        }
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    private String safe(String s) {
        return (s == null || s.isEmpty()) ? "--" : s;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvName, tvInfo, tvStatus;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvStudentName);
            tvInfo = itemView.findViewById(R.id.tvStudentInfo);
            tvStatus = itemView.findViewById(R.id.tvRegStatus);
        }
    }
}