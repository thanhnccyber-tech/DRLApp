package com.example.drlapp.ui.student;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.models.Event;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.StudentEventHelper;
import com.example.drlapp.utils.UiHelper;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// Adapter hiển thị danh sách sự kiện dành cho Sinh viên
public class StudentEventAdapter extends RecyclerView.Adapter<StudentEventAdapter.ViewHolder> {

    // Interface sự kiện click item
    public interface OnEventClickListener {
        void onEventClick(Event event);
    }

    // Khai báo biến
    private final List<Event> events;
    private final Map<String, String> registrationStatus;
    private final OnEventClickListener listener;
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());

    // Khởi tạo Adapter
    public StudentEventAdapter(List<Event> events, Map<String, String> registrationStatus,
                               OnEventClickListener listener) {
        this.events = events;
        this.registrationStatus = registrationStatus;
        this.listener = listener;
    }

    // Tạo ViewHolder và nạp Layout
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_student_event, parent, false);
        return new ViewHolder(v);
    }

    // Gán dữ liệu lên ViewHolder
    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Event e = events.get(position);
        boolean isDrl = Constants.POINT_TYPE_DRL.equals(e.getPointType());

        // Hộp ngày tháng
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(e.getStartTime());
        h.tvDay.setText(String.valueOf(cal.get(Calendar.DAY_OF_MONTH)));
        h.tvMonth.setText("Th" + (cal.get(Calendar.MONTH) + 1));
        h.layoutDateBox.setBackgroundResource(isDrl ? R.drawable.bg_date_box_green : R.drawable.bg_date_box_orange);
        int dateColor = h.itemView.getContext().getColor(isDrl ? R.color.green_ok : R.color.orange_warn);
        h.tvDay.setTextColor(dateColor);
        h.tvMonth.setTextColor(dateColor);

        // Thông tin sự kiện và địa điểm
        h.tvTitle.setText(e.getTitle());
        h.tvSubtitle.setText(e.getLocation() + " · " + timeFormat.format(new Date(e.getStartTime())));

        // Huy hiệu điểm số
        h.tvPointBadge.setText(StudentEventHelper.pointBadge(e));
        UiHelper.pill(h.tvPointBadge, isDrl ? UiHelper.PILL_GREEN : UiHelper.PILL_ORANGE);

        // Số chỗ đăng ký
        h.tvSlots.setText(e.getRegisteredCount() + "/" + e.getMaxParticipants() + " SV");

        // Nhãn trạng thái đăng ký của sinh viên
        StudentEventHelper.Action action = StudentEventHelper.resolve(
                e, registrationStatus.get(e.getId()), System.currentTimeMillis());
        h.tvAction.setText(action.label);
        UiHelper.pill(h.tvAction, action.pillKind);

        // Sự kiện click item
        h.itemView.setOnClickListener(v -> listener.onEventClick(e));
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
        final TextView tvDay, tvMonth, tvTitle, tvSubtitle, tvPointBadge, tvAction, tvSlots;

        // Ánh xạ View
        ViewHolder(@NonNull View itemView) {
            super(itemView);
            layoutDateBox = itemView.findViewById(R.id.layoutDateBox);
            tvDay = itemView.findViewById(R.id.tvDay);
            tvMonth = itemView.findViewById(R.id.tvMonth);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvSubtitle = itemView.findViewById(R.id.tvSubtitle);
            tvPointBadge = itemView.findViewById(R.id.tvPointBadge);
            tvAction = itemView.findViewById(R.id.tvAction);
            tvSlots = itemView.findViewById(R.id.tvSlots);
        }
    }
}
