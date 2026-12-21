package com.example.drlapp.ui.student;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.ui.common.ProfileActivity;
import com.example.drlapp.models.Event;
import com.example.drlapp.models.EventRegistration;
import com.example.drlapp.models.Semester;
import com.example.drlapp.models.User;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.ScoreHelper;
import com.example.drlapp.utils.SemesterHelper;
import com.example.drlapp.utils.UserSession;
import com.google.android.gms.tasks.Tasks;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Fragment Trang chủ dành cho Sinh viên (Tổng quan điểm & Sự kiện sắp diễn ra)
public class StudentHomeFragment extends Fragment {

    // Khai báo View giao diện
    private TextView tvName, tvStudentInfo, tvHomeDrl, tvHomeGrade, tvHomeSemester,
            tvHomeCtxh, tvHomeCtxhNote, tvUpcomingEmpty, tvAvatarInitial;
    private LinearProgressIndicator progressHomeCtxh;

    // Khai báo danh sách và Adapter sự kiện sắp tới
    private final List<Event> upcoming = new ArrayList<>();
    private final Map<String, String> regStatus = new HashMap<>();
    private StudentEventAdapter adapter;

    // Khai báo dữ liệu người dùng và học kỳ
    private User user;
    private Semester semester;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_student_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);

        // Ánh xạ View giao diện
        tvName = v.findViewById(R.id.tvName);
        tvStudentInfo = v.findViewById(R.id.tvStudentInfo);
        tvAvatarInitial = v.findViewById(R.id.btnHomeProfile);
        tvAvatarInitial.setOnClickListener(x -> {
            Intent profile = new Intent(requireContext(), ProfileActivity.class);
            profile.putExtra(StudentMainActivity.EXTRA_STUDENT_MODE, true);
            startActivity(profile);
        });
        tvHomeDrl = v.findViewById(R.id.tvHomeDrl);
        tvHomeGrade = v.findViewById(R.id.tvHomeGrade);
        tvHomeSemester = v.findViewById(R.id.tvHomeSemester);
        tvHomeCtxh = v.findViewById(R.id.tvHomeCtxh);
        tvHomeCtxhNote = v.findViewById(R.id.tvHomeCtxhNote);
        tvUpcomingEmpty = v.findViewById(R.id.tvUpcomingEmpty);
        progressHomeCtxh = v.findViewById(R.id.progressHomeCtxh);

        // Cấu hình RecyclerView sự kiện sắp diễn ra
        RecyclerView rv = v.findViewById(R.id.rvUpcoming);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new StudentEventAdapter(upcoming, regStatus, event -> {
            Intent i = new Intent(requireContext(), StudentEventDetailActivity.class);
            i.putExtra(StudentEventDetailActivity.EXTRA_EVENT_ID, event.getId());
            startActivity(i);
        });
        rv.setAdapter(adapter);

        // Sự kiện chuyển sang Tab danh sách sự kiện
        v.findViewById(R.id.tvSeeAllEvents).setOnClickListener(x -> {
            if (getActivity() instanceof StudentMainActivity) {
                ((StudentMainActivity) getActivity()).openEventsTab();
            }
        });

        // Tải thông tin người dùng
        UserSession.load(new UserSession.Callback() {
            @Override
            public void onLoaded(User u) {
                user = u;
                String fullName = u.getFullName() != null ? u.getFullName() : "--";
                tvName.setText(fullName);
                tvAvatarInitial.setText(initialOf(fullName));
                tvStudentInfo.setText("MSSV: " + safe(u.getStudentId()) + " · Lớp: " + safe(u.getClassName()));
                reload();
            }

            @Override
            public void onError(String message) {
                tvName.setText(message);
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        if (user != null) reload();
    }

    // Tải lại tổng điểm và sự kiện sắp tới
    private void reload() {
        SemesterHelper.loadAll(new SemesterHelper.Callback() {
            @Override
            public void onLoaded(List<Semester> list) {
                if (!isAdded()) return;
                semester = SemesterHelper.pickDefault(list);
                ScoreHelper.loadAndSync(user, semester, new ScoreHelper.Callback() {
                    @Override
                    public void onResult(ScoreHelper.Result r) {
                        if (!isAdded()) return;
                        tvHomeDrl.setText(String.valueOf(r.drlTotal));
                        tvHomeGrade.setText("Xếp loại: " + ScoreHelper.grade(r.drlTotal));
                        tvHomeSemester.setText(semester != null ? semester.getName() : "Chưa có học kỳ");
                        int required = Constants.CTXH_REQUIRED_POINTS;
                        tvHomeCtxh.setText(r.ctxhTotal + "/" + required);
                        progressHomeCtxh.setProgress(Math.min(100, r.ctxhTotal * 100 / required));
                        tvHomeCtxhNote.setText(r.ctxhTotal >= required ? "Đã đủ điểm"
                                : "Còn thiếu " + (required - r.ctxhTotal) + " điểm");
                    }

                    @Override public void onError(String message) {}
                });
            }

            @Override public void onError(String message) {}
        });
        loadUpcoming();
    }

    // Tải danh sách tối đa 3 sự kiện sắp diễn ra
    private void loadUpcoming() {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        Tasks.whenAllSuccess(
                db.collection(Constants.COL_EVENTS).get(),
                db.collection(Constants.COL_REGISTRATIONS).whereEqualTo("studentUid", user.getUid()).get()
        ).addOnSuccessListener(results -> {
            if (!isAdded()) return;
            regStatus.clear();
            for (DocumentSnapshot doc : ((QuerySnapshot) results.get(1)).getDocuments()) {
                EventRegistration reg = doc.toObject(EventRegistration.class);
                if (reg != null && reg.getEventId() != null) regStatus.put(reg.getEventId(), reg.getStatus());
            }
            long now = System.currentTimeMillis();
            upcoming.clear();
            for (DocumentSnapshot doc : ((QuerySnapshot) results.get(0)).getDocuments()) {
                Event e = doc.toObject(Event.class);
                if (e == null) continue;
                e.setId(doc.getId());
                if (Constants.EVENT_STATUS_OPEN.equals(e.getStatus()) && e.getEndTime() >= now) upcoming.add(e);
            }
            upcoming.sort((a, b) -> Long.compare(a.getStartTime(), b.getStartTime()));
            while (upcoming.size() > 3) upcoming.remove(upcoming.size() - 1);
            adapter.notifyDataSetChanged();
            tvUpcomingEmpty.setVisibility(upcoming.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    // Chuỗi an toàn
    private static String safe(String s) {
        return s != null ? s : "--";
    }

    // Lấy ký tự đầu cho Avatar
    private static String initialOf(String name) {
        if (name == null || name.trim().isEmpty() || "--".equals(name)) return "SV";
        String trimmed = name.trim();
        return trimmed.substring(0, 1).toUpperCase(java.util.Locale.getDefault());
    }
}
