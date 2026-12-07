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

public class CriterionAdapter extends RecyclerView.Adapter<CriterionAdapter.ViewHolder> {

    public interface OnCriterionActionListener {
        void onEdit(Criterion criterion);
        void onDelete(Criterion criterion);
    }

    private final List<Criterion> list;
    private final OnCriterionActionListener listener;

    public CriterionAdapter(List<Criterion> list, OnCriterionActionListener listener) {
        this.list = list;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_criterion, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Criterion c = list.get(position);
        holder.tvTitle.setText(c.getCode() + ". " + c.getName());
        holder.tvDesc.setText(c.getDescription() != null && !c.getDescription().isEmpty()
                ? c.getDescription() : "Không có mô tả");
        holder.tvMaxScore.setText("Tối đa: " + c.getMaxScore() + "đ");

        holder.itemView.setOnClickListener(v -> listener.onEdit(c));
        holder.itemView.setOnLongClickListener(v -> {
            listener.onDelete(c);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvDesc, tvMaxScore;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvCriterionTitle);
            tvDesc = itemView.findViewById(R.id.tvCriterionDesc);
            tvMaxScore = itemView.findViewById(R.id.tvCriterionMaxScore);
        }
    }
}