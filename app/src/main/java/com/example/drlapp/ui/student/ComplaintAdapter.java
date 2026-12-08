package com.example.drlapp.ui.student;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.models.Complaint;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.DateTimeUtils;
import com.example.drlapp.utils.UiHelper;

import java.util.List;

public class ComplaintAdapter extends RecyclerView.Adapter<ComplaintAdapter.ViewHolder> {

    private final List<Complaint> items;

    public ComplaintAdapter(List<Complaint> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_complaint, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Complaint c = items.get(position);
        h.tvTarget.setText(c.getTargetLabel());
        String sub = DateTimeUtils.formatDateTime(c.getCreatedAt());
        if (c.getSemesterName() != null) sub += " · " + c.getSemesterName();
        h.tvSub.setText(sub);
        h.tvReason.setText(c.getReason());

        if (Constants.COMPLAINT_STATUS_ACCEPTED.equals(c.getStatus())) {
            h.tvStatus.setText("Chấp nhận");
            UiHelper.pill(h.tvStatus, UiHelper.PILL_GREEN);
        } else if (Constants.COMPLAINT_STATUS_REJECTED.equals(c.getStatus())) {
            h.tvStatus.setText("Từ chối");
            UiHelper.pill(h.tvStatus, UiHelper.PILL_RED);
        } else {
            h.tvStatus.setText("Đang xử lý");
            UiHelper.pill(h.tvStatus, UiHelper.PILL_ORANGE);
        }

        if (c.getResponse() != null && !c.getResponse().isEmpty()) {
            h.tvResponse.setText("Phản hồi: " + c.getResponse());
            h.tvResponse.setVisibility(View.VISIBLE);
        } else {
            h.tvResponse.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvTarget, tvSub, tvStatus, tvReason, tvResponse;

        ViewHolder(@NonNull View v) {
            super(v);
            tvTarget = v.findViewById(R.id.tvTarget);
            tvSub = v.findViewById(R.id.tvSub);
            tvStatus = v.findViewById(R.id.tvStatus);
            tvReason = v.findViewById(R.id.tvReason);
            tvResponse = v.findViewById(R.id.tvResponse);
        }
    }
}
