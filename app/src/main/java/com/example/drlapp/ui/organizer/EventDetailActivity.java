package com.example.drlapp.ui.organizer;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.models.Event;
import com.example.drlapp.models.EventRegistration;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.DateTimeUtils;
import com.example.drlapp.utils.EventHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

public class EventDetailActivity extends AppCompatActivity {

    public static final String EXTRA_EVENT_ID = "extra_event_id";

    private TextView tvDetailTitle, tvDetailDesc, tvDetailMeta, tvRegHeader;
    private LinearLayout layoutOrganizerActions;
    private View btnOpenAttendance;

    private final List<EventRegistration> registrationList = new ArrayList<>();
    private RegistrationAdapter regAdapter;

    private FirebaseFirestore db;
    private String eventId;
    private Event currentEvent;
    private ListenerRegistration eventListener, regListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_event_detail);

        db = FirebaseFirestore.getInstance();
        eventId = getIntent().getStringExtra(EXTRA_EVENT_ID);
        if (eventId == null) {
            finish();
            return;
        }

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        tvDetailTitle = findViewById(R.id.tvDetailTitle);
        tvDetailDesc = findViewById(R.id.tvDetailDesc);
        tvDetailMeta = findViewById(R.id.tvDetailMeta);
        tvRegHeader = findViewById(R.id.tvRegHeader);
        layoutOrganizerActions = findViewById(R.id.layoutOrganizerActions);
        btnOpenAttendance = findViewById(R.id.btnOpenAttendance);

        RecyclerView rvRegistrations = findViewById(R.id.rvRegistrations);
        rvRegistrations.setLayoutManager(new LinearLayoutManager(this));
        regAdapter = new RegistrationAdapter(registrationList);
        rvRegistrations.setAdapter(regAdapter);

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

        findViewById(R.id.btnEditEvent).setOnClickListener(v -> {
            Intent intent = new Intent(this, CreateEditEventActivity.class);
            intent.putExtra(CreateEditEventActivity.EXTRA_EVENT_ID, eventId);
            startActivity(intent);
        });

        findViewById(R.id.btnCancelEvent).setOnClickListener(v -> confirmCancelEvent());

        listenEventDetail();
        listenRegistrations();
    }

    private void listenEventDetail() {
        eventListener = db.collection(Constants.COL_EVENTS).document(eventId)
                .addSnapshotListener((doc, e) -> {
                    if (e != null || doc == null || !doc.exists()) return;
                    currentEvent = doc.toObject(Event.class);
                    if (currentEvent == null) return;

                    tvDetailTitle.setText(currentEvent.getTitle());
                    tvDetailDesc.setText(currentEvent.getDescription() != null && !currentEvent.getDescription().isEmpty()
                            ? currentEvent.getDescription() : "Không có mô tả");

                    updateEventMeta();

                    boolean isOpen = Constants.EVENT_STATUS_OPEN.equals(currentEvent.getStatus());
                    btnOpenAttendance.setVisibility(isOpen ? View.VISIBLE : View.GONE);
                    layoutOrganizerActions.setVisibility(isOpen ? View.VISIBLE : View.GONE);
                });
    }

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

                    int max = currentEvent != null ? currentEvent.getMaxParticipants() : 0;
                    tvRegHeader.setText("Danh sách sinh viên đăng ký (" + registrationList.size() + "/" + max + ")");
                    updateEventMeta();
                });
    }

    private void updateEventMeta() {
        if (currentEvent == null) return;
        String pointInfo = "+" + currentEvent.getPoints() + " điểm " + currentEvent.getPointType()
                + (currentEvent.getCriterionName() != null ? " (" + currentEvent.getCriterionName() + ")" : "");
        String statusText = EventHelper.getRegistrationStatusLabel(currentEvent, System.currentTimeMillis());

        tvDetailMeta.setText(
                "• Đăng ký: " + DateTimeUtils.formatTimeRange(
                        currentEvent.getRegistrationStartTime(), currentEvent.getRegistrationEndTime()) + "\n"
                        + "• Diễn ra: " + DateTimeUtils.formatTimeRange(
                        currentEvent.getStartTime(), currentEvent.getEndTime()) + "\n"
                        + "• Địa điểm: " + currentEvent.getLocation() + "\n"
                        + "• Quy đổi: " + pointInfo + "\n"
                        + "• Số lượng: " + registrationList.size() + "/" + currentEvent.getMaxParticipants() + " SV\n"
                        + "• Trạng thái: " + statusText
        );
    }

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

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (eventListener != null) eventListener.remove();
        if (regListener != null) regListener.remove();
    }
}