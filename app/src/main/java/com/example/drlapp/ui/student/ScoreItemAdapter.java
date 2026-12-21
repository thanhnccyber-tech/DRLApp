package com.example.drlapp.ui.student;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.utils.DateTimeUtils;
import com.example.drlapp.utils.ScoreHelper;
import com.example.drlapp.utils.UiHelper;

import java.util.List;

// Adapter hiển thị các mục điểm rèn luyện & CTXH đã được cộng
public class ScoreItemAdapter extends RecyclerView.Adapter<ScoreItemAdapter.ViewHolder> {

    // Khai báo danh sách
    private final List<ScoreHelper.Item> items;

    // Khởi tạo Adapter
    public ScoreItemAdapter(List<ScoreHelper.Item> items) {
        this.items = items;
    }

    // Tạo ViewHolder và nạp Layout
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_score_history, parent, false));
    }

    // Gán dữ liệu lên ViewHolder
    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        ScoreHelper.Item it = items.get(position);
        h.tvTitle.setText(it.title);
        String sub = DateTimeUtils.formatDateTime(it.time) + " · " + it.source;
        if (it.criterionName != null) sub += " · " + it.criterionName;
        h.tvSub.setText(sub);
        h.tvPoints.setText(UiHelper.formatPoints(it.points));
    }

    // Lấy số lượng phần tử
    @Override
    public int getItemCount() {
        return items.size();
    }

    // Class ViewHolder
    static class ViewHolder extends RecyclerView.ViewHolder {
        // Khai báo View
        final TextView tvTitle, tvSub, tvPoints;

        // Ánh xạ View
        ViewHolder(@NonNull View v) {
            super(v);
            tvTitle = v.findViewById(R.id.tvTitle);
            tvSub = v.findViewById(R.id.tvSub);
            tvPoints = v.findViewById(R.id.tvPoints);
        }
    }
}
