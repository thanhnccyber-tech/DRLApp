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

/** Một dòng "nhãn — giá trị/tối đa — thanh tiến độ" dùng cho điểm theo tiêu chí và điểm qua các học kỳ. */
public class ProgressRowAdapter extends RecyclerView.Adapter<ProgressRowAdapter.ViewHolder> {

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

    private final List<Row> rows;

    public ProgressRowAdapter(List<Row> rows) {
        this.rows = rows;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_progress_row, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Row r = rows.get(position);
        h.tvLabel.setText(r.label);
        h.tvValue.setText(r.value + "/" + r.max);
        h.progress.setProgress(r.max > 0 ? Math.min(100, r.value * 100 / r.max) : 0);
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvLabel, tvValue;
        final LinearProgressIndicator progress;

        ViewHolder(@NonNull View v) {
            super(v);
            tvLabel = v.findViewById(R.id.tvLabel);
            tvValue = v.findViewById(R.id.tvValue);
            progress = v.findViewById(R.id.progress);
        }
    }
}
