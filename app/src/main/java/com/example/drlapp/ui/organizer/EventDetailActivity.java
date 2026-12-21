package com.example.drlapp.ui.organizer;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.models.Event;
import com.example.drlapp.models.EventRegistration;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.DateTimeUtils;
import com.example.drlapp.utils.EventHelper;
import com.example.drlapp.utils.UiHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

// Màn hình chi tiết sự kiện dành cho Ban tổ chức
public class EventDetailActivity extends AppCompatActivity {

    // Khai báo Hằng số Intent Extra
    public static final String EXTRA_EVENT_ID = "extra_event_id";

    // Khai báo các View giao diện
    private TextView tvDetailPointBadge, tvDetailStatus, tvDetailTitle, tvDetailDesc;
    private TextView tvRegTime, tvEventTime, tvEventLocation;
    private TextView tvSlotSummary, tvAttendedSummary, tvRegHeader, tvEmptyReg;
    private LinearProgressIndicator progressSlots;
    private LinearLayout layoutOrganizerActions;
    private View btnOpenAttendance;

    // Khai báo danh sách và Adapter đăng ký
    private final List<EventRegistration> registrationList = new ArrayList<>();
    private RegistrationAdapter regAdapter;

    // Khai báo Firestore và biến quản lý sự kiện
    private FirebaseFirestore db;
    private String eventId;
    private Event currentEvent;
    private ListenerRegistration eventListener, regListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_event_detail);

        // Khởi tạo Firebase
        db = FirebaseFirestore.getInstance();
        eventId = getIntent().getStringExtra(EXTRA_EVENT_ID);
        if (eventId == null) {
            finish();
            return;
        }

        // Cấu hình Toolbar
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        // Ánh xạ View giao diện
        tvDetailPointBadge = findViewById(R.id.tvDetailPointBadge);
        tvDetailStatus = findViewById(R.id.tvDetailStatus);
        tvDetailTitle = findViewById(R.id.tvDetailTitle);
        tvDetailDesc = findViewById(R.id.tvDetailDesc);
        tvRegTime = findViewById(R.id.tvRegTime);
        tvEventTime = findViewById(R.id.tvEventTime);
        tvEventLocation = findViewById(R.id.tvEventLocation);
        tvSlotSummary = findViewById(R.id.tvSlotSummary);
        tvAttendedSummary = findViewById(R.id.tvAttendedSummary);
        progressSlots = findViewById(R.id.progressSlots);
        tvRegHeader = findViewById(R.id.tvRegHeader);
        tvEmptyReg = findViewById(R.id.tvEmptyReg);
        layoutOrganizerActions = findViewById(R.id.layoutOrganizerActions);
        btnOpenAttendance = findViewById(R.id.btnOpenAttendance);

        // Cấu hình RecyclerView danh sách sinh viên đăng ký
        RecyclerView rvRegistrations = findViewById(R.id.rvRegistrations);
        rvRegistrations.setLayoutManager(new LinearLayoutManager(this));
        regAdapter = new RegistrationAdapter(registrationList);
        rvRegistrations.setAdapter(regAdapter);

        // Sự kiện mở màn hình điểm danh QR
        btnOpenAttendance.setOnClickListener(v -> {
            String reason = EventHelper.getQrUnavailableReason(currentEvent, System.currentTimeMillis());
            if (reason != null) {
                Toast.makeText(this, reason, Toast.LENGTH_LONG).show();
                return;
            }
            Intent intent = new Intent(this, EventAttendanceActivity.class);
            intent.putExtra(EventAttendanceActivity.EXTRA_EVENT_ID, eventId);
            startActivity(intent);
        });

        // Sự kiện chỉnh sửa sự kiện
        findViewById(R.id.btnEditEvent).setOnClickListener(v -> {
            Intent intent = new Intent(this, CreateEditEventActivity.class);
            intent.putExtra(CreateEditEventActivity.EXTRA_EVENT_ID, eventId);
            startActivity(intent);
        });

        // Sự kiện hủy sự kiện
        findViewById(R.id.btnCancelEvent).setOnClickListener(v -> confirmCancelEvent());

        // Lắng nghe dữ liệu sự kiện và danh sách đăng ký
        listenEventDetail();
        listenRegistrations();
    }

    // Lắng nghe thông tin chi tiết sự kiện theo thời gian thực
    private void listenEventDetail() {
        eventListener = db.collection(Constants.COL_EVENTS).document(eventId)
                .addSnapshotListener((doc, e) -> {
                    if (e != null || doc == null || !doc.exists()) return;
                    currentEvent = doc.toObject(Event.class);
                    if (currentEvent == null) return;

                    bindEventInfo();

                    boolean isOpen = Constants.EVENT_STATUS_OPEN.equals(currentEvent.getStatus());
                    btnOpenAttendance.setVisibility(isOpen ? View.VISIBLE : View.GONE);
                    layoutOrganizerActions.setVisibility(isOpen ? View.VISIBLE : View.GONE);
                });
    }

    // Lắng nghe danh sách sinh viên đăng ký theo thời gian thực
    private void listenRegistrations() {
        regListener = db.collection(Constants.COL_REGISTRATIONS)
                .whereEqualTo("eventId", eventId)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null || snapshots == null) return;
                    registrationList.clear();
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        EventRegistration reg = doc.toObject(EventRegistration.class);
                        if (reg != null) {
                            reg.setId(doc.getId());
                            registrationList.add(reg);
                        }
                    }
                    registrationList.sort((a, b) -> Long.compare(a.getRegisteredAt(), b.getRegisteredAt()));
                    regAdapter.notifyDataSetChanged();

                    tvEmptyReg.setVisibility(registrationList.isEmpty() ? View.VISIBLE : View.GONE);
                    updateRegistrationStats();
                });
    }

    // Gán dữ liệu sự kiện lên giao diện
    private void bindEventInfo() {
        if (currentEvent == null) return;

        boolean isDrl = Constants.POINT_TYPE_DRL.equals(currentEvent.getPointType());
        String badge = "+" + currentEvent.getPoints() + " " + currentEvent.getPointType();
        if (isDrl && !TextUtils.isEmpty(currentEvent.getCriterionName())) {
            badge += " (" + currentEvent.getCriterionName() + ")";
        }
        tvDetailPointBadge.setText(badge);
        UiHelper.pill(tvDetailPointBadge, isDrl ? UiHelper.PILL_GREEN : UiHelper.PILL_ORANGE);

        long now = System.currentTimeMillis();
        tvDetailStatus.setText(EventHelper.getRegistrationStatusLabel(currentEvent, now));
        if (Constants.EVENT_STATUS_CANCELLED.equals(currentEvent.getStatus())) {
            UiHelper.pill(tvDetailStatus, UiHelper.PILL_RED);
        } else if (EventHelper.isRegistrationOpen(currentEvent, now)) {
            tvDetailStatus.setBackgroundResource(R.drawable.bg_pill_blue_light);
            tvDetailStatus.setTextColor(ContextCompat.getColor(this, R.color.text_link));
        } else {
            UiHelper.pill(tvDetailStatus, UiHelper.PILL_GREY);
        }

        tvDetailTitle.setText(currentEvent.getTitle());
        tvDetailDesc.setText(!TextUtils.isEmpty(currentEvent.getDescription())
                ? currentEvent.getDescription() : "Không có mô tả");

        tvRegTime.setText(DateTimeUtils.formatTimeRange(
                currentEvent.getRegistrationStartTime(), currentEvent.getRegistrationEndTime()));
        tvEventTime.setText(DateTimeUtils.formatTimeRange(
                currentEvent.getStartTime(), currentEvent.getEndTime()));
        tvEventLocation.setText(!TextUtils.isEmpty(currentEvent.getLocation())
                ? currentEvent.getLocation() : "--");

        updateRegistrationStats();
    }

    // Cập nhật thống kê số lượng đăng ký và điểm danh
    private void updateRegistrationStats() {
        int regCount = registrationList.size();
        int max = currentEvent != null ? currentEvent.getMaxParticipants() : 0;
        int attendedCount = 0;
        for (EventRegistration reg : registrationList) {
            if (Constants.REG_STATUS_ATTENDED.equals(reg.getStatus())) {
                attendedCount++;
            }
        }

        tvSlotSummary.setText(regCount + "/" + max + " SV");
        progressSlots.setMax(Math.max(max, 1));
        progressSlots.setProgress(Math.min(regCount, Math.max(max, 1)));
        tvAttendedSummary.setText("Đã điểm danh: " + attendedCount + " / " + regCount + " SV");
        tvRegHeader.setText("Danh sách sinh viên đăng ký (" + regCount + "/" + max + ")");
    }

    // Xác nhận hủy sự kiện
    private void confirmCancelEvent() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Hủy sự kiện")
                .setMessage("Bạn chắc chắn muốn hủy sự kiện này? Thao tác này không thể hoàn tác.")
                .setPositiveButton("Hủy sự kiện", (dialog, which) ->
                        db.collection(Constants.COL_EVENTS).document(eventId)
                                .update("status", Constants.EVENT_STATUS_CANCELLED)
                                .addOnSuccessListener(unused ->
                                        Toast.makeText(this, "Đã hủy sự kiện", Toast.LENGTH_SHORT).show()))
                .setNegativeButton("Đóng", null)
                .show();
    }

    // Hủy listeners khi Activity bị hủy
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (eventListener != null) eventListener.remove();
        if (regListener != null) regListener.remove();
    }
}
