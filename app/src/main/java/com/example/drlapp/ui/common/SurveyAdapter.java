package com.example.drlapp.ui.common;

import android.content.Context;
import android.content.res.ColorStateList;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.models.Survey;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.DateTimeUtils;
import com.example.drlapp.utils.UiHelper;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Adapter hiển thị danh sách các bài khảo sát cộng điểm
public class SurveyAdapter extends RecyclerView.Adapter<SurveyAdapter.ViewHolder> {

    // Interface xử lý thao tác trên item khảo sát
    public interface OnSurveyActionListener {
        void onItemClick(Survey survey);
        void onTakeSurvey(Survey survey);
        void onApprove(Survey survey);
        void onReject(Survey survey);
    }

    // Khai báo biến
    private final List<Survey> surveyList;
    private final String userRole;
    private final OnSurveyActionListener listener;
    private final Set<String> completedSurveyIds = new HashSet<>();

    // Khởi tạo Adapter
    public SurveyAdapter(List<Survey> surveyList, String userRole, OnSurveyActionListener listener) {
        this.surveyList = surveyList;
        this.userRole = userRole;
        this.listener = listener;
    }

    // Cập nhật danh sách mã khảo sát sinh viên đã hoàn thành
    public void setCompletedSurveyIds(Set<String> completedIds) {
        completedSurveyIds.clear();
        if (completedIds != null) {
            completedSurveyIds.addAll(completedIds);
        }
        notifyDataSetChanged();
    }

    // Kiểm tra khảo sát đã duyệt và đang trong thời gian mở
    public static boolean isSurveyOngoing(Survey s, long now) {
        if (s == null || !Constants.SURVEY_STATUS_APPROVED.equals(s.getStatus())) return false;
        boolean started = s.getStartTime() <= 0 || now >= s.getStartTime();
        boolean notEnded = s.getEndTime() <= 0 || now <= s.getEndTime();
        return started && notEnded;
    }

    // Kiểm tra khảo sát chưa tới thời gian mở
    public static boolean isSurveyUpcoming(Survey s, long now) {
        return s != null && s.getStartTime() > 0 && now < s.getStartTime();
    }

    // Kiểm tra khảo sát đã quá hạn
    public static boolean isSurveyExpired(Survey s, long now) {
        return s != null && s.getEndTime() > 0 && now > s.getEndTime();
    }

    // Chuyển mã loại điểm sang nhãn hiển thị
    public static String formatPointType(String pointType) {
        if (Constants.POINT_TYPE_CTXH.equals(pointType)) return "CTXH";
        return "ĐRL";
    }

    // Tạo ViewHolder và nạp Layout
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_survey, parent, false);
        return new ViewHolder(v);
    }

    // Gán dữ liệu lên ViewHolder
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Survey s = surveyList.get(position);
        Context context = holder.itemView.getContext();
        long now = System.currentTimeMillis();

        // Thông tin cơ bản
        holder.tvSurveyTitle.setText(s.getTitle() != null ? s.getTitle() : "");
        if (TextUtils.isEmpty(s.getDescription())) {
            holder.tvSurveyDescription.setVisibility(View.GONE);
        } else {
            holder.tvSurveyDescription.setVisibility(View.VISIBLE);
            holder.tvSurveyDescription.setText(s.getDescription());
        }
        holder.tvSurveyPoints.setText("+" + s.getPoints() + " " + formatPointType(s.getPointType()));

        String criterionName = !TextUtils.isEmpty(s.getCriterionName())
                ? s.getCriterionName() : "Khảo sát cộng điểm";
        holder.tvSurveyCriterion.setText("Tiêu chí: " + criterionName);

        boolean isStudent = Constants.ROLE_STUDENT.equals(userRole);
        boolean isCompleted = isStudent && s.getId() != null && completedSurveyIds.contains(s.getId());
        boolean isUpcoming = isSurveyUpcoming(s, now);
        boolean isExpired = isSurveyExpired(s, now);
        boolean isApproved = Constants.SURVEY_STATUS_APPROVED.equals(s.getStatus());

        // Thời gian bắt đầu hoặc hạn chót
        if (isStudent && isUpcoming) {
            holder.tvSurveyTime.setText("Mở lúc: " + DateTimeUtils.formatDateTime(s.getStartTime()));
        } else {
            String endTimeStr = s.getEndTime() > 0
                    ? DateTimeUtils.formatDateTime(s.getEndTime()) : "Không giới hạn";
            holder.tvSurveyTime.setText("Hạn chót: " + endTimeStr);
        }

        // Nhãn trạng thái theo vai trò
        if (isStudent) {
            if (isCompleted) {
                holder.tvSurveyStatus.setText("ĐÃ HOÀN THÀNH");
                UiHelper.pill(holder.tvSurveyStatus, UiHelper.PILL_GREEN);
            } else if (!isApproved || isExpired) {
                holder.tvSurveyStatus.setText("ĐÃ ĐÓNG");
                UiHelper.pill(holder.tvSurveyStatus, UiHelper.PILL_GREY);
            } else if (isUpcoming) {
                holder.tvSurveyStatus.setText("SẮP MỞ");
                UiHelper.pill(holder.tvSurveyStatus, UiHelper.PILL_ORANGE);
            } else {
                holder.tvSurveyStatus.setText("ĐANG MỞ");
                UiHelper.pill(holder.tvSurveyStatus, UiHelper.PILL_BLUE);
            }
        } else {
            String status = s.getStatus();
            if (Constants.SURVEY_STATUS_PENDING.equals(status)) {
                holder.tvSurveyStatus.setText("CHỜ DUYỆT");
                UiHelper.pill(holder.tvSurveyStatus, UiHelper.PILL_ORANGE);
            } else if (Constants.SURVEY_STATUS_APPROVED.equals(status)) {
                if (isExpired) {
                    holder.tvSurveyStatus.setText("ĐÃ HẾT HẠN");
                    UiHelper.pill(holder.tvSurveyStatus, UiHelper.PILL_GREY);
                } else {
                    holder.tvSurveyStatus.setText("ĐÃ DUYỆT");
                    UiHelper.pill(holder.tvSurveyStatus, UiHelper.PILL_GREEN);
                }
            } else if (Constants.SURVEY_STATUS_REJECTED.equals(status)) {
                holder.tvSurveyStatus.setText("TỪ CHỐI");
                UiHelper.pill(holder.tvSurveyStatus, UiHelper.PILL_RED);
            } else {
                holder.tvSurveyStatus.setText("ĐÃ ĐÓNG");
                UiHelper.pill(holder.tvSurveyStatus, UiHelper.PILL_GREY);
            }
        }

        // Nút thao tác theo vai trò và trạng thái
        if (Constants.ROLE_ADMIN.equals(userRole) && Constants.SURVEY_STATUS_PENDING.equals(s.getStatus())) {
            holder.layoutAdminAction.setVisibility(View.VISIBLE);
            holder.btnTakeSurvey.setVisibility(View.GONE);
            holder.btnApprove.setOnClickListener(v -> {
                if (listener != null) listener.onApprove(s);
            });
            holder.btnReject.setOnClickListener(v -> {
                if (listener != null) listener.onReject(s);
            });
        } else if (isStudent) {
            holder.layoutAdminAction.setVisibility(View.GONE);
            holder.btnTakeSurvey.setVisibility(View.VISIBLE);
            if (isCompleted) {
                styleActionButton(context, holder.btnTakeSurvey, "Đã hoàn thành", false);
                holder.btnTakeSurvey.setOnClickListener(null);
            } else if (!isApproved || isExpired) {
                styleActionButton(context, holder.btnTakeSurvey, "Đã kết thúc", false);
                holder.btnTakeSurvey.setOnClickListener(null);
            } else if (isUpcoming) {
                styleActionButton(context, holder.btnTakeSurvey, "Chưa đến giờ mở", false);
                holder.btnTakeSurvey.setOnClickListener(null);
            } else {
                styleActionButton(context, holder.btnTakeSurvey, "Làm khảo sát ngay", true);
                holder.btnTakeSurvey.setOnClickListener(v -> {
                    if (listener != null) listener.onTakeSurvey(s);
                });
            }
        } else {
            holder.layoutAdminAction.setVisibility(View.GONE);
            holder.btnTakeSurvey.setVisibility(View.GONE);
            holder.btnTakeSurvey.setOnClickListener(null);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(s);
        });
    }

    // Đồng bộ màu nền và màu chữ cho nút làm khảo sát
    private void styleActionButton(Context context, Button button, String label, boolean enabled) {
        button.setText(label);
        button.setEnabled(enabled);
        int bgColor = ContextCompat.getColor(context, enabled ? R.color.blue_primary : R.color.grey_chip);
        int textColor = ContextCompat.getColor(context, enabled ? R.color.white : R.color.grey_text);
        button.setBackgroundTintList(ColorStateList.valueOf(bgColor));
        button.setTextColor(textColor);
    }

    // Lấy số lượng phần tử
    @Override
    public int getItemCount() {
        return surveyList.size();
    }

    // Class ViewHolder
    public static class ViewHolder extends RecyclerView.ViewHolder {
        // Khai báo View
        final TextView tvSurveyStatus, tvSurveyPoints, tvSurveyTitle,
                tvSurveyDescription, tvSurveyCriterion, tvSurveyTime;
        final LinearLayout layoutAdminAction;
        final Button btnApprove, btnReject, btnTakeSurvey;

        // Ánh xạ View
        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvSurveyStatus = itemView.findViewById(R.id.tvSurveyStatus);
            tvSurveyPoints = itemView.findViewById(R.id.tvSurveyPoints);
            tvSurveyTitle = itemView.findViewById(R.id.tvSurveyTitle);
            tvSurveyDescription = itemView.findViewById(R.id.tvSurveyDescription);
            tvSurveyCriterion = itemView.findViewById(R.id.tvSurveyCriterion);
            tvSurveyTime = itemView.findViewById(R.id.tvSurveyTime);
            layoutAdminAction = itemView.findViewById(R.id.layoutAdminAction);
            btnApprove = itemView.findViewById(R.id.btnApprove);
            btnReject = itemView.findViewById(R.id.btnReject);
            btnTakeSurvey = itemView.findViewById(R.id.btnTakeSurvey);
        }
    }
}