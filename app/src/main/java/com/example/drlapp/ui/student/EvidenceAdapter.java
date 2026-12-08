package com.example.drlapp.ui.student;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.models.Evidence;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.DateTimeUtils;
import com.example.drlapp.utils.UiHelper;

import java.util.List;

public class EvidenceAdapter extends RecyclerView.Adapter<EvidenceAdapter.ViewHolder> {

    private final List<Evidence> items;

    public EvidenceAdapter(List<Evidence> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_evidence, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Evidence e = items.get(position);
        h.tvTitle.setText(e.getTitle());

        String type = Constants.POINT_TYPE_CTXH.equals(e.getPointType()) ? "CTXH"
                : "ĐRL" + (e.getCriterionName() != null ? " · " + e.getCriterionName() : "");
        h.tvSub.setText(type + " · " + DateTimeUtils.formatDateTime(e.getActivityTime()));

        String note = null;
        if (Constants.EVIDENCE_STATUS_APPROVED.equals(e.getStatus())) {
            h.tvStatus.setText("Đã duyệt " + UiHelper.formatPoints(e.getPoints()));
            UiHelper.pill(h.tvStatus, UiHelper.PILL_GREEN);
            note = e.getReviewerNote();
        } else if (Constants.EVIDENCE_STATUS_REJECTED.equals(e.getStatus())) {
            h.tvStatus.setText("Từ chối");
            UiHelper.pill(h.tvStatus, UiHelper.PILL_RED);
            note = e.getReviewerNote() != null && !e.getReviewerNote().isEmpty()
                    ? "Lý do: " + e.getReviewerNote() : null;
        } else {
            h.tvStatus.setText("Chờ duyệt");
            UiHelper.pill(h.tvStatus, UiHelper.PILL_ORANGE);
        }
        if (note != null && !note.isEmpty()) {
            h.tvNote.setText(note);
            h.tvNote.setVisibility(View.VISIBLE);
        } else {
            h.tvNote.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvTitle, tvSub, tvStatus, tvNote;

        ViewHolder(@NonNull View v) {
            super(v);
            tvTitle = v.findViewById(R.id.tvTitle);
            tvSub = v.findViewById(R.id.tvSub);
            tvStatus = v.findViewById(R.id.tvStatus);
            tvNote = v.findViewById(R.id.tvNote);
        }
    }
}
