package com.example.drlapp.ui.admin;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.models.User;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.UiHelper;
import com.google.android.material.button.MaterialButton;

import java.util.List;

public class UserAdapter extends RecyclerView.Adapter<UserAdapter.ViewHolder> {

    public interface OnUserActionListener {
        void onChangeRole(User user);
        void onToggleLock(User user);
    }

    private final List<User> users;
    private final String currentAdminUid;
    private final OnUserActionListener listener;

    public UserAdapter(List<User> users, String currentAdminUid, OnUserActionListener listener) {
        this.users = users;
        this.currentAdminUid = currentAdminUid;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_user, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        User u = users.get(position);
        h.tvFullName.setText(u.getFullName() != null && !u.getFullName().isEmpty() ? u.getFullName() : "--");
        h.tvEmail.setText(u.getEmail() != null ? u.getEmail() : "--");
        h.tvMeta.setText("Mã: " + safe(u.getStudentId())
                + " · Lớp: " + safe(u.getClassName())
                + " · Khoa: " + safe(u.getFaculty()));

        String role = u.getRole();
        if (Constants.ROLE_ADMIN.equals(role)) {
            h.tvRole.setText("Quản trị viên");
            UiHelper.pill(h.tvRole, UiHelper.PILL_BLUE);
        } else if (Constants.ROLE_ORGANIZER.equals(role)) {
            h.tvRole.setText("Ban tổ chức");
            UiHelper.pill(h.tvRole, UiHelper.PILL_ORANGE);
        } else {
            h.tvRole.setText("Sinh viên");
            UiHelper.pill(h.tvRole, UiHelper.PILL_GREY);
        }

        if (u.isActive()) {
            h.tvStatus.setText("Hoạt động");
            UiHelper.pill(h.tvStatus, UiHelper.PILL_GREEN);
            h.btnToggleLock.setText("Khóa");
            h.btnToggleLock.setTextColor(h.itemView.getContext().getColor(R.color.red_err));
        } else {
            h.tvStatus.setText("Đã khóa");
            UiHelper.pill(h.tvStatus, UiHelper.PILL_RED);
            h.btnToggleLock.setText("Mở khóa");
            h.btnToggleLock.setTextColor(h.itemView.getContext().getColor(R.color.green_ok));
        }

        boolean isSelfOrAdmin = Constants.ROLE_ADMIN.equals(role)
                || (currentAdminUid != null && currentAdminUid.equals(u.getUid()));
        h.btnChangeRole.setVisibility(isSelfOrAdmin ? View.GONE : View.VISIBLE);
        h.btnToggleLock.setVisibility(isSelfOrAdmin ? View.GONE : View.VISIBLE);

        h.btnChangeRole.setOnClickListener(v -> listener.onChangeRole(u));
        h.btnToggleLock.setOnClickListener(v -> listener.onToggleLock(u));
    }

    @Override
    public int getItemCount() {
        return users.size();
    }

    private String safe(String s) {
        return (s == null || s.trim().isEmpty()) ? "--" : s.trim();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvFullName, tvEmail, tvMeta, tvRole, tvStatus;
        final MaterialButton btnChangeRole, btnToggleLock;

        ViewHolder(@NonNull View v) {
            super(v);
            tvFullName = v.findViewById(R.id.tvFullName);
            tvEmail = v.findViewById(R.id.tvEmail);
            tvMeta = v.findViewById(R.id.tvMeta);
            tvRole = v.findViewById(R.id.tvRole);
            tvStatus = v.findViewById(R.id.tvStatus);
            btnChangeRole = v.findViewById(R.id.btnChangeRole);
            btnToggleLock = v.findViewById(R.id.btnToggleLock);
        }
    }
}