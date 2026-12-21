package com.example.drlapp.ui.student;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.models.Event;
import com.example.drlapp.models.EventRegistration;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.EventHelper;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// Fragment danh sách sự kiện cho Sinh viên (tìm kiếm & lọc theo trạng thái/loại điểm)
public class StudentEventsFragment extends Fragment {

    // Khai báo danh sách và Map lượt đăng ký
    private final List<Event> allEvents = new ArrayList<>();
    private final List<Event> shownEvents = new ArrayList<>();
    private final Map<String, String> registrationStatus = new HashMap<>();

    // Khai báo View giao diện và Adapter
    private StudentEventAdapter adapter;
    private TextView tvEmptyState;
    private ProgressBar progressBar;
    private TextInputEditText edtSearch;
    private ChipGroup chipGroupStatus, chipGroupType;

    // Khai báo Listeners Firestore
    private ListenerRegistration eventListener, regListener;
    private boolean eventsLoaded = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_student_events, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Ánh xạ View giao diện
        tvEmptyState = view.findViewById(R.id.tvEmptyState);
        progressBar = view.findViewById(R.id.progressBar);
        edtSearch = view.findViewById(R.id.edtSearch);
        chipGroupStatus = view.findViewById(R.id.chipGroupStatus);
        chipGroupType = view.findViewById(R.id.chipGroupType);

        // Cấu hình RecyclerView
        RecyclerView rv = view.findViewById(R.id.rvEvents);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new StudentEventAdapter(shownEvents, registrationStatus, event -> {
            Intent intent = new Intent(requireContext(), StudentEventDetailActivity.class);
            intent.putExtra(StudentEventDetailActivity.EXTRA_EVENT_ID, event.getId());
            startActivity(intent);
        });
        rv.setAdapter(adapter);

        // Lắng nghe từ khóa tìm kiếm và chọn Chip lọc
        edtSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { applyFilters(); }
        });
        chipGroupStatus.setOnCheckedStateChangeListener((group, ids) -> applyFilters());
        chipGroupType.setOnCheckedStateChangeListener((group, ids) -> applyFilters());

        // Lắng nghe dữ liệu
        listenData();
    }

    // Lắng nghe sự kiện và trạng thái đăng ký cá nhân theo thời gian thực
    private void listenData() {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) return;

        regListener = db.collection(Constants.COL_REGISTRATIONS)
                .whereEqualTo("studentUid", uid)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null || snapshots == null || !isAdded()) return;
                    registrationStatus.clear();
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        EventRegistration reg = doc.toObject(EventRegistration.class);
                        if (reg != null && reg.getEventId() != null) {
                            registrationStatus.put(reg.getEventId(), reg.getStatus());
                        }
                    }
                    applyFilters();
                });

        eventListener = db.collection(Constants.COL_EVENTS)
                .addSnapshotListener((snapshots, e) -> {
                    if (!isAdded()) return;
                    progressBar.setVisibility(View.GONE);
                    if (e != null) {
                        Toast.makeText(requireContext(), "Lỗi tải sự kiện: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (snapshots == null) return;
                    allEvents.clear();
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        Event ev = doc.toObject(Event.class);
                        if (ev != null) {
                            ev.setId(doc.getId());
                            allEvents.add(ev);
                        }
                    }
                    eventsLoaded = true;
                    applyFilters();
                });
    }

    // Lọc sự kiện theo tiêu chí chọn
    private void applyFilters() {
        if (!eventsLoaded || !isAdded()) return;
        long now = System.currentTimeMillis();
        String keyword = normalize(edtSearch.getText() != null ? edtSearch.getText().toString() : "");
        int statusChip = chipGroupStatus.getCheckedChipId();
        int typeChip = chipGroupType.getCheckedChipId();

        shownEvents.clear();
        for (Event e : allEvents) {
            String reg = registrationStatus.get(e.getId());
            boolean cancelled = Constants.EVENT_STATUS_CANCELLED.equals(e.getStatus());
            boolean ended = cancelled || Constants.EVENT_STATUS_COMPLETED.equals(e.getStatus())
                    || (e.getEndTime() > 0 && now > e.getEndTime());

            boolean statusOk;
            if (statusChip == R.id.chipOpen) {
                statusOk = EventHelper.isRegistrationOpen(e, now);
            } else if (statusChip == R.id.chipRegistered) {
                statusOk = Constants.REG_STATUS_REGISTERED.equals(reg);
            } else if (statusChip == R.id.chipAttended) {
                statusOk = Constants.REG_STATUS_ATTENDED.equals(reg);
            } else if (statusChip == R.id.chipAll) {
                statusOk = true;
            } else {
                statusOk = !ended;
            }
            if (!statusOk) continue;

            if (typeChip == R.id.chipTypeDrl && !Constants.POINT_TYPE_DRL.equals(e.getPointType())) continue;
            if (typeChip == R.id.chipTypeCtxh && !Constants.POINT_TYPE_CTXH.equals(e.getPointType())) continue;

            if (!keyword.isEmpty()) {
                String haystack = normalize(e.getTitle() + " " + e.getLocation() + " "
                        + (e.getCriterionName() != null ? e.getCriterionName() : ""));
                if (!haystack.contains(keyword)) continue;
            }
            shownEvents.add(e);
        }

        boolean newestFirst = statusChip == R.id.chipAttended || statusChip == R.id.chipAll;
        shownEvents.sort((a, b) -> newestFirst
                ? Long.compare(b.getStartTime(), a.getStartTime())
                : Long.compare(a.getStartTime(), b.getStartTime()));

        adapter.notifyDataSetChanged();
        tvEmptyState.setVisibility(shownEvents.isEmpty() ? View.VISIBLE : View.GONE);
    }

    // Chuẩn hóa chuỗi tiếng Việt không dấu cho tìm kiếm
    private static String normalize(String s) {
        String n = Normalizer.normalize(s, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .replace('đ', 'd').replace('Đ', 'D');
        return n.toLowerCase(Locale.ROOT).trim();
    }

    // Hủy listeners khi Fragment bị onDestroyView
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (eventListener != null) eventListener.remove();
        if (regListener != null) regListener.remove();
        eventsLoaded = false;
    }
}
