package com.example.drlapp.ui.organizer;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.models.Event;
import com.example.drlapp.ui.common.NotificationsActivity;
import com.example.drlapp.ui.common.ProfileActivity;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.EventHelper;
import com.example.drlapp.utils.NotificationHelper;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class OrganizerMainActivity extends AppCompatActivity {

    private final List<Event> allEvents = new ArrayList<>();
    private final List<Event> filteredEvents = new ArrayList<>();
    private EventAdapter adapter;

    private TextView tvOrganizerName, tvOrganizerSub, btnHomeProfile;
    private TextView tvStatTotal, tvStatOpen, tvEmptyState;
    private TextInputEditText edtSearch;
    private ChipGroup chipGroupFilter;

    private FirebaseFirestore db;
    private ListenerRegistration eventListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_organizer_main);
        NotificationHelper.syncFcmToken();

        db = FirebaseFirestore.getInstance();

        tvOrganizerName = findViewById(R.id.tvOrganizerName);
        tvOrganizerSub = findViewById(R.id.tvOrganizerSub);
        btnHomeProfile = findViewById(R.id.btnHomeProfile);
        tvStatTotal = findViewById(R.id.tvStatTotal);
        tvStatOpen = findViewById(R.id.tvStatOpen);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        edtSearch = findViewById(R.id.edtSearch);
        chipGroupFilter = findViewById(R.id.chipGroupFilter);

        findViewById(R.id.btnHomeNotifications).setOnClickListener(v ->
                startActivity(new Intent(this, NotificationsActivity.class)));
        btnHomeProfile.setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));
        findViewById(R.id.fabCreateEvent).setOnClickListener(v ->
                startActivity(new Intent(this, CreateEditEventActivity.class)));

        RecyclerView rvEvents = findViewById(R.id.rvEvents);
        rvEvents.setLayoutManager(new LinearLayoutManager(this));
        adapter = new EventAdapter(filteredEvents, event -> {
            Intent intent = new Intent(this, EventDetailActivity.class);
            intent.putExtra(EventDetailActivity.EXTRA_EVENT_ID, event.getId());
            startActivity(intent);
        });
        rvEvents.setAdapter(adapter);

        edtSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        chipGroupFilter.setOnCheckedStateChangeListener((group, checkedIds) -> applyFilters());

        loadOrganizerInfo();
        listenMyEvents();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!allEvents.isEmpty()) {
            updateStats();
            applyFilters();
        }
    }

    private void loadOrganizerInfo() {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) return;

        db.collection(Constants.COL_USERS).document(uid).get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) return;
                    String fullName = doc.getString("fullName");
                    String faculty = doc.getString("faculty");

                    if (!TextUtils.isEmpty(fullName)) {
                        tvOrganizerName.setText(fullName);
                        String trimmed = fullName.trim();
                        btnHomeProfile.setText(trimmed.substring(0, 1).toUpperCase(Locale.ROOT));
                    }
                    tvOrganizerSub.setText(!TextUtils.isEmpty(faculty)
                            ? "Ban tổ chức · " + faculty
                            : "Ban tổ chức");
                });
    }

    private void listenMyEvents() {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) return;

        eventListener = db.collection(Constants.COL_EVENTS)
                .whereEqualTo("organizerUid", uid)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) {
                        Toast.makeText(this, "Lỗi tải sự kiện: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (snapshots == null) return;

                    allEvents.clear();
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        Event event = doc.toObject(Event.class);
                        if (event != null) {
                            event.setId(doc.getId());
                            allEvents.add(event);
                        }
                    }
                    allEvents.sort((a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
                    updateStats();
                    applyFilters();
                });
    }

    private void updateStats() {
        long now = System.currentTimeMillis();
        int openCount = 0;
        for (Event event : allEvents) {
            if (EventHelper.isRegistrationOpen(event, now)) {
                openCount++;
            }
        }
        tvStatTotal.setText(String.valueOf(allEvents.size()));
        tvStatOpen.setText(String.valueOf(openCount));
    }

    private void applyFilters() {
        String query = edtSearch.getText() != null
                ? edtSearch.getText().toString().trim().toLowerCase(Locale.ROOT)
                : "";
        int checkedId = chipGroupFilter.getCheckedChipId();
        long now = System.currentTimeMillis();

        filteredEvents.clear();
        for (Event event : allEvents) {
            if (!matchesStatus(event, checkedId, now)) continue;

            if (!query.isEmpty()) {
                String title = event.getTitle() != null ? event.getTitle().toLowerCase(Locale.ROOT) : "";
                String location = event.getLocation() != null ? event.getLocation().toLowerCase(Locale.ROOT) : "";
                if (!title.contains(query) && !location.contains(query)) continue;
            }
            filteredEvents.add(event);
        }

        adapter.notifyDataSetChanged();
        if (allEvents.isEmpty()) {
            tvEmptyState.setText("Chưa có sự kiện nào.\nBấm \"Tạo sự kiện\" bên dưới để bắt đầu.");
            tvEmptyState.setVisibility(View.VISIBLE);
        } else if (filteredEvents.isEmpty()) {
            tvEmptyState.setText("Không tìm thấy sự kiện phù hợp.");
            tvEmptyState.setVisibility(View.VISIBLE);
        } else {
            tvEmptyState.setVisibility(View.GONE);
        }
    }

    private boolean matchesStatus(Event event, int checkedId, long now) {
        boolean isCancelled = Constants.EVENT_STATUS_CANCELLED.equals(event.getStatus());
        if (checkedId == R.id.chipOpen) {
            return EventHelper.isRegistrationOpen(event, now);
        }
        if (checkedId == R.id.chipOngoing) {
            return !isCancelled && event.getStartTime() > 0 && now >= event.getStartTime() && now <= event.getEndTime();
        }
        if (checkedId == R.id.chipEnded) {
            return !isCancelled && event.getEndTime() > 0 && now > event.getEndTime();
        }
        if (checkedId == R.id.chipCancelled) {
            return isCancelled;
        }
        return true;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (eventListener != null) eventListener.remove();
    }
}