package com.example.drlapp.ui.admin;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.models.Event;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.UiHelper;
import com.google.android.material.button.MaterialButton;

import java.util.List;

// Adapter hiển thị đề xuất cộng điểm sự kiện cho Admin
public class EventProposalAdapter extends RecyclerView.Adapter<EventProposalAdapter.ViewHolder> {

    // Class đại diện mục đề xuất sự kiện
    public static class ProposalItem {
        public final Event event;
        public final int attendedCount;

        public ProposalItem(Event event, int attendedCount) {
            this.event = event;
            this.attendedCount = attendedCount;
        }
    }

    // Interface thao tác duyệt cộng điểm hàng loạt
    public interface OnProposalActionListener {
        void onApproveBatch(ProposalItem item);
    }

    // Khai báo biến
    private final List<ProposalItem> items;
    private final OnProposalActionListener listener;

    // Khởi tạo Adapter
    public EventProposalAdapter(List<ProposalItem> items, OnProposalActionListener listener) {
        this.items = items;
        this.listener = listener;
    }

    // Tạo ViewHolder và nạp Layout
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_event_proposal, parent, false);
        return new ViewHolder(v);
    }

    // Gán dữ liệu lên ViewHolder
    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        ProposalItem item = items.get(position);
        Event ev = item.event;

        h.tvEventTitle.setText(!TextUtils.isEmpty(ev.getTitle()) ? ev.getTitle() : "--");

        // Huy hiệu điểm số
        boolean isDrl = Constants.POINT_TYPE_DRL.equals(ev.getPointType());
        String badge = "+" + ev.getPoints() + " " + (!TextUtils.isEmpty(ev.getPointType()) ? ev.getPointType() : "điểm");
        if (isDrl && !TextUtils.isEmpty(ev.getCriterionName())) {
            badge += " (" + ev.getCriterionName() + ")";
        }
        h.tvEventPoints.setText(badge);
        UiHelper.pill(h.tvEventPoints, isDrl ? UiHelper.PILL_GREEN : UiHelper.PILL_ORANGE);

        // Thông tin số sinh viên điểm danh
        h.tvEventMeta.setText("Đã điểm danh: " + item.attendedCount + " SV · Chờ duyệt cộng điểm");
        h.btnApproveBatch.setOnClickListener(v -> listener.onApproveBatch(item));
    }

    // Lấy số lượng phần tử
    @Override
    public int getItemCount() {
        return items.size();
    }

    // Class ViewHolder
    static class ViewHolder extends RecyclerView.ViewHolder {
        // Khai báo View
        final TextView tvEventTitle, tvEventPoints, tvEventMeta;
        final MaterialButton btnApproveBatch;

        // Ánh xạ View
        ViewHolder(@NonNull View v) {
            super(v);
            tvEventTitle = v.findViewById(R.id.tvEventTitle);
            tvEventPoints = v.findViewById(R.id.tvEventPoints);
            tvEventMeta = v.findViewById(R.id.tvEventMeta);
            btnApproveBatch = v.findViewById(R.id.btnApproveBatch);
        }
    }
}
