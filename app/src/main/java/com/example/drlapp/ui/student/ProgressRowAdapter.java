package com.example.drlapp.ui.student;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.List;

// Adapter hiển thị dòng thông số kèm thanh tiến độ
public class ProgressRowAdapter extends RecyclerView.Adapter<ProgressRowAdapter.ViewHolder> {

    // Model đại diện cho một dòng tiến độ
    public static class Row {
        public final String label;
        public final int value;
        public final int max;

        public Row(String label, int value, int max) {
            this.label = label;
            this.value = value;
            this.max = max;
        }
    }

    // Khai báo biến
    private final List<Row> rows;

    // Khởi tạo Adapter
    public ProgressRowAdapter(List<Row> rows) {
        this.rows = rows;
    }

    // Tạo ViewHolder và nạp Layout
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_progress_row, parent, false));
    }

    // Gán dữ liệu lên ViewHolder
    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Row r = rows.get(position);
        h.tvLabel.setText(r.label);
        h.tvValue.setText(r.value + "/" + r.max);
        h.progress.setProgress(r.max > 0 ? Math.min(100, r.value * 100 / r.max) : 0);
    }

    // Lấy số lượng phần tử
    @Override
    public int getItemCount() {
        return rows.size();
    }

    // Class ViewHolder
    static class ViewHolder extends RecyclerView.ViewHolder {
        // Khai báo View
        final TextView tvLabel, tvValue;
        final LinearProgressIndicator progress;

        // Ánh xạ View
        ViewHolder(@NonNull View v) {
            super(v);
            tvLabel = v.findViewById(R.id.tvLabel);
            tvValue = v.findViewById(R.id.tvValue);
            progress = v.findViewById(R.id.progress);
        }
    }
}
