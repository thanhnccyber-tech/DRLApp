package com.example.drlapp.ui.admin;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.models.Criterion;

import java.util.List;

// Adapter hiển thị danh sách tiêu chí rèn luyện
public class CriterionAdapter extends RecyclerView.Adapter<CriterionAdapter.ViewHolder> {

    // Interface thao tác chỉnh sửa/xóa tiêu chí
    public interface OnCriterionActionListener {
        void onEdit(Criterion criterion);
        void onDelete(Criterion criterion);
    }

    // Khai báo biến
    private final List<Criterion> list;
    private final OnCriterionActionListener listener;

    // Khởi tạo Adapter
    public CriterionAdapter(List<Criterion> list, OnCriterionActionListener listener) {
        this.list = list;
        this.listener = listener;
    }

    // Tạo ViewHolder và nạp Layout
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_criterion, parent, false);
        return new ViewHolder(view);
    }

    // Gán dữ liệu lên ViewHolder
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Criterion c = list.get(position);
        holder.tvTitle.setText(c.getCode() + ". " + c.getName());
        holder.tvDesc.setText(c.getDescription() != null && !c.getDescription().isEmpty()
                ? c.getDescription() : "Không có mô tả");
        holder.tvMaxScore.setText("Tối đa: " + c.getMaxScore() + "đ");

        // Sự kiện click để sửa, nhấn giữ để xóa
        holder.itemView.setOnClickListener(v -> listener.onEdit(c));
        holder.itemView.setOnLongClickListener(v -> {
            listener.onDelete(c);
            return true;
        });
    }

    // Lấy số lượng phần tử
    @Override
    public int getItemCount() {
        return list.size();
    }

    // Class ViewHolder
    static class ViewHolder extends RecyclerView.ViewHolder {
        // Khai báo View
        TextView tvTitle, tvDesc, tvMaxScore;

        // Ánh xạ View
        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvCriterionTitle);
            tvDesc = itemView.findViewById(R.id.tvCriterionDesc);
            tvMaxScore = itemView.findViewById(R.id.tvCriterionMaxScore);
        }
    }
}
