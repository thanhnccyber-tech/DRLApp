package com.example.drlapp.ui.organizer;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.models.Event;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.DateTimeUtils;
import com.example.drlapp.utils.EventHelper;

import java.util.List;

public class EventAdapter extends RecyclerView.Adapter<EventAdapter.ViewHolder> {

    public interface OnEventClickListener {
        void onEventClick(Event event);
    }

    private final List<Event> events;
    private final OnEventClickListener listener;

    public EventAdapter(List<Event> events, OnEventClickListener listener) {
        this.events = events;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_event, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Event e = events.get(position);
        holder.tvTitle.setText(e.getTitle());
        holder.tvTime.setText(
                "Đăng ký: " + DateTimeUtils.formatTimeRange(e.getRegistrationStartTime(), e.getRegistrationEndTime())
                        + "\nDiễn ra: " + DateTimeUtils.formatTimeRange(e.getStartTime(), e.getEndTime())
        );
        holder.tvLocation.setText("Địa điểm: " + e.getLocation());
        holder.tvSlots.setText(e.getRegisteredCount() + "/" + e.getMaxParticipants() + " SV");

        String badge = "+" + e.getPoints() + " " + e.getPointType();
        if (Constants.POINT_TYPE_DRL.equals(e.getPointType()) && e.getCriterionName() != null) {
            badge += " (" + e.getCriterionName() + ")";
        }
        holder.tvPointBadge.setText(badge);

        long now = System.currentTimeMillis();
        holder.tvStatus.setText(EventHelper.getRegistrationStatusLabel(e, now));
        if (Constants.EVENT_STATUS_CANCELLED.equals(e.getStatus())) {
            holder.tvStatus.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.red_err));
        } else if (EventHelper.isRegistrationOpen(e, now)) {
            holder.tvStatus.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_link));
        } else {
            holder.tvStatus.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_secondary));
        }

        holder.itemView.setOnClickListener(v -> listener.onEventClick(e));
    }

    @Override
    public int getItemCount() {
        return events.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvPointBadge, tvStatus, tvTitle, tvTime, tvLocation, tvSlots;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvPointBadge = itemView.findViewById(R.id.tvEventPointBadge);
            tvStatus = itemView.findViewById(R.id.tvEventStatus);
            tvTitle = itemView.findViewById(R.id.tvEventTitle);
            tvTime = itemView.findViewById(R.id.tvEventTime);
            tvLocation = itemView.findViewById(R.id.tvEventLocation);
            tvSlots = itemView.findViewById(R.id.tvEventSlots);
        }
    }
}