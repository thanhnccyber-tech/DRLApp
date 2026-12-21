package com.example.drlapp.ui.organizer;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.models.Event;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.DateTimeUtils;
import com.example.drlapp.utils.EventHelper;
import com.example.drlapp.utils.UiHelper;

import java.util.Calendar;
import java.util.List;

// Adapter hiển thị danh sách sự kiện cho Ban tổ chức
public class EventAdapter extends RecyclerView.Adapter<EventAdapter.ViewHolder> {

    // Interface xử lý sự kiện click item
    public interface OnEventClickListener {
        void onEventClick(Event event);
    }

    // Khai báo biến
    private final List<Event> events;
    private final OnEventClickListener listener;

    // Khởi tạo Adapter
    public EventAdapter(List<Event> events, OnEventClickListener listener) {
        this.events = events;
        this.listener = listener;
    }

    // Tạo ViewHolder và nạp Layout
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_event, parent, false);
        return new ViewHolder(view);
    }

    // Gán dữ liệu lên ViewHolder
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Event e = events.get(position);
        boolean isDrl = Constants.POINT_TYPE_DRL.equals(e.getPointType());

        // Hộp ngày tháng
        if (e.getStartTime() > 0) {
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(e.getStartTime());
            holder.tvDay.setText(String.valueOf(cal.get(Calendar.DAY_OF_MONTH)));
            holder.tvMonth.setText("Th" + (cal.get(Calendar.MONTH) + 1));
        } else {
            holder.tvDay.setText("--");
            holder.tvMonth.setText("");
        }

        // Màu hộp ngày tháng theo loại điểm
        holder.layoutDateBox.setBackgroundResource(
                isDrl ? R.drawable.bg_date_box_green : R.drawable.bg_date_box_orange);
        int dateColor = ContextCompat.getColor(
                holder.itemView.getContext(), isDrl ? R.color.green_ok : R.color.orange_warn);
        holder.tvDay.setTextColor(dateColor);
        holder.tvMonth.setTextColor(dateColor);

        // Thông tin sự kiện
        holder.tvTitle.setText(e.getTitle());
        holder.tvTime.setText(
                "Đăng ký: " + DateTimeUtils.formatTimeRange(e.getRegistrationStartTime(), e.getRegistrationEndTime())
                        + "\nDiễn ra: " + DateTimeUtils.formatTimeRange(e.getStartTime(), e.getEndTime())
        );
        holder.tvLocation.setText("Địa điểm: " + e.getLocation());
        holder.tvSlots.setText(e.getRegisteredCount() + "/" + e.getMaxParticipants() + " SV");

        // Huy hiệu điểm số
        String badge = "+" + e.getPoints() + " " + e.getPointType();
        if (isDrl && e.getCriterionName() != null) {
            badge += " (" + e.getCriterionName() + ")";
        }
        holder.tvPointBadge.setText(badge);
        UiHelper.pill(holder.tvPointBadge, isDrl ? UiHelper.PILL_GREEN : UiHelper.PILL_ORANGE);

        // Trạng thái đăng ký
        long now = System.currentTimeMillis();
        holder.tvStatus.setText(EventHelper.getRegistrationStatusLabel(e, now));
        if (Constants.EVENT_STATUS_CANCELLED.equals(e.getStatus())) {
            holder.tvStatus.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.red_err));
        } else if (EventHelper.isRegistrationOpen(e, now)) {
            holder.tvStatus.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_link));
        } else {
            holder.tvStatus.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_secondary));
        }

        // Sự kiện click item
        holder.itemView.setOnClickListener(v -> listener.onEventClick(e));
    }

    // Lấy số lượng phần tử
    @Override
    public int getItemCount() {
        return events.size();
    }

    // Class ViewHolder
    static class ViewHolder extends RecyclerView.ViewHolder {
        // Khai báo View
        final LinearLayout layoutDateBox;
        final TextView tvDay, tvMonth, tvPointBadge, tvStatus, tvTitle, tvTime, tvLocation, tvSlots;

        // Ánh xạ View từ layout
        ViewHolder(@NonNull View itemView) {
            super(itemView);
            layoutDateBox = itemView.findViewById(R.id.layoutDateBox);
            tvDay = itemView.findViewById(R.id.tvEventDay);
            tvMonth = itemView.findViewById(R.id.tvEventMonth);
            tvPointBadge = itemView.findViewById(R.id.tvEventPointBadge);
            tvStatus = itemView.findViewById(R.id.tvEventStatus);
            tvTitle = itemView.findViewById(R.id.tvEventTitle);
            tvTime = itemView.findViewById(R.id.tvEventTime);
            tvLocation = itemView.findViewById(R.id.tvEventLocation);
            tvSlots = itemView.findViewById(R.id.tvEventSlots);
        }
    }
}
