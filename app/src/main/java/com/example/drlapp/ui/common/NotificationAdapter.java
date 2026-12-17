package com.example.drlapp.ui.common;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.models.AppNotification;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.ViewHolder> {

    public interface OnNotificationClickListener {
        void onClick(AppNotification item);
    }

    private final List<AppNotification> items;
    private final OnNotificationClickListener listener;
    private final SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());

    public NotificationAdapter(List<AppNotification> items, OnNotificationClickListener listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_notification, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        AppNotification item = items.get(position);
        h.tvTitle.setText(item.getTitle() != null ? item.getTitle() : "Thông báo");
        h.tvBody.setText(item.getBody() != null ? item.getBody() : "");
        h.tvTime.setText(item.getCreatedAt() > 0 ? sdf.format(new Date(item.getCreatedAt())) : "");
        h.dotUnread.setVisibility(item.isRead() ? View.GONE : View.VISIBLE);
        h.itemView.setAlpha(item.isRead() ? 0.72f : 1.0f);

        h.itemView.setOnClickListener(v -> listener.onClick(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvTitle, tvBody, tvTime;
        final View dotUnread;

        ViewHolder(@NonNull View v) {
            super(v);
            tvTitle = v.findViewById(R.id.tvTitle);
            tvBody = v.findViewById(R.id.tvBody);
            tvTime = v.findViewById(R.id.tvTime);
            dotUnread = v.findViewById(R.id.dotUnread);
        }
    }
}