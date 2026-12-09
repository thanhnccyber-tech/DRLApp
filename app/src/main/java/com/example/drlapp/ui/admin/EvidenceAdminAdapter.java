package com.example.drlapp.ui.admin;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.models.Evidence;
import com.example.drlapp.utils.UiHelper;
import com.google.android.material.button.MaterialButton;

import java.util.List;

public class EvidenceAdminAdapter extends RecyclerView.Adapter<EvidenceAdminAdapter.ViewHolder> {

    public interface OnEvidenceActionListener {
        void onViewImage(Evidence evidence);
        void onApprove(Evidence evidence);
        void onReject(Evidence evidence);
    }

    private final List<Evidence> items;
    private final OnEvidenceActionListener listener;

    public EvidenceAdminAdapter(List<Evidence> items, OnEvidenceActionListener listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_evidence_admin, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Evidence e = items.get(position);
        h.tvTitle.setText(safe(e.getTitle()));

        h.tvPoints.setText("+" + e.getPoints() + " điểm");
        UiHelper.pill(h.tvPoints, UiHelper.PILL_BLUE);

        h.tvStudent.setText("Mã SV (UID): " + safe(e.getStudentUid()));
        h.tvDescription.setText(safe(e.getDescription()));

        boolean hasImage = e.getImageUrl() != null && !e.getImageUrl().trim().isEmpty();
        h.btnViewImage.setVisibility(hasImage ? View.VISIBLE : View.GONE);

        h.btnViewImage.setOnClickListener(v -> listener.onViewImage(e));
        h.btnApprove.setOnClickListener(v -> listener.onApprove(e));
        h.btnReject.setOnClickListener(v -> listener.onReject(e));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private String safe(String s) {
        return (s == null || s.trim().isEmpty()) ? "--" : s.trim();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvTitle, tvPoints, tvStudent, tvDescription;
        final MaterialButton btnViewImage, btnReject, btnApprove;

        ViewHolder(@NonNull View v) {
            super(v);
            tvTitle = v.findViewById(R.id.tvTitle);
            tvPoints = v.findViewById(R.id.tvPoints);
            tvStudent = v.findViewById(R.id.tvStudent);
            tvDescription = v.findViewById(R.id.tvDescription);
            btnViewImage = v.findViewById(R.id.btnViewImage);
            btnReject = v.findViewById(R.id.btnReject);
            btnApprove = v.findViewById(R.id.btnApprove);
        }
    }
}