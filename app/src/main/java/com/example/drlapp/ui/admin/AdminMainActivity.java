package com.example.drlapp.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.drlapp.R;
import com.example.drlapp.ui.common.NotificationsActivity;
import com.example.drlapp.ui.common.ProfileActivity;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.NotificationHelper;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// Màn hình chính của Admin (Quản trị viên)
public class AdminMainActivity extends AppCompatActivity {

    // Khai báo View giao diện
    private TextView tvAdminName, tvAdminSub, btnHomeProfile;
    private TextView tvStatStudents, tvStatEvidences, tvStatComplaints;

    // Khai báo kết nối Firestore và danh sách Listener
    private FirebaseFirestore db;
    private final List<ListenerRegistration> listeners = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_main);

        // Đồng bộ token FCM cho thông báo
        NotificationHelper.syncFcmToken();

        // Khởi tạo Firebase
        db = FirebaseFirestore.getInstance();

        // Ánh xạ View giao diện
        tvAdminName = findViewById(R.id.tvAdminName);
        tvAdminSub = findViewById(R.id.tvAdminSub);
        btnHomeProfile = findViewById(R.id.btnHomeProfile);
        tvStatStudents = findViewById(R.id.tvStatStudents);
        tvStatEvidences = findViewById(R.id.tvStatEvidences);
        tvStatComplaints = findViewById(R.id.tvStatComplaints);

        // Thiết lập sự kiện nút bấm điều hướng
        findViewById(R.id.btnHomeNotifications).setOnClickListener(v ->
                startActivity(new Intent(this, NotificationsActivity.class)));
        btnHomeProfile.setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));

        // Sự kiện click các thẻ thống kê nhanh
        findViewById(R.id.cardStatStudents).setOnClickListener(v ->
                startActivity(new Intent(this, UserManagementActivity.class)));
        findViewById(R.id.cardStatEvidences).setOnClickListener(v ->
                startActivity(new Intent(this, ApproveProofsActivity.class)));
        findViewById(R.id.cardStatComplaints).setOnClickListener(v ->
                startActivity(new Intent(this, ScorePublishActivity.class)));

        // Sự kiện click các thẻ chức năng quản trị
        findViewById(R.id.cardSemesterCriteria).setOnClickListener(v ->
                startActivity(new Intent(this, SemesterCriteriaActivity.class)));
        findViewById(R.id.cardApproveProofs).setOnClickListener(v ->
                startActivity(new Intent(this, ApproveProofsActivity.class)));
        findViewById(R.id.cardScorePublish).setOnClickListener(v ->
                startActivity(new Intent(this, ScorePublishActivity.class)));
        findViewById(R.id.cardSurveys).setOnClickListener(v ->
                startActivity(new Intent(this, com.example.drlapp.ui.common.ManageSurveysActivity.class)));
        findViewById(R.id.cardUserManagement).setOnClickListener(v ->
                startActivity(new Intent(this, UserManagementActivity.class)));
        findViewById(R.id.cardStatistics).setOnClickListener(v ->
                startActivity(new Intent(this, StatisticsActivity.class)));

        // Tải thông tin Admin và theo dõi số liệu Dashboard
        loadAdminInfo();
        listenDashboardData();
    }

    // Tải thông tin cá nhân Admin
    private void loadAdminInfo() {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) return;

        db.collection(Constants.COL_USERS).document(uid).get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) return;
                    String fullName = doc.getString("fullName");
                    if (!TextUtils.isEmpty(fullName)) {
                        String trimmed = fullName.trim();
                        tvAdminName.setText(trimmed);
                        btnHomeProfile.setText(trimmed.substring(0, 1).toUpperCase(Locale.ROOT));
                    }
                });
    }

    // Lắng nghe theo dõi số liệu Dashboard theo thời gian thực
    private void listenDashboardData() {
        // Tải tên học kỳ đang hoạt động
        listeners.add(db.collection(Constants.COL_SEMESTERS)
                .whereEqualTo("active", true)
                .limit(1)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null || snapshots == null) return;
                    if (!snapshots.isEmpty()) {
                        String name = snapshots.getDocuments().get(0).getString("name");
                        tvAdminSub.setText(!TextUtils.isEmpty(name)
                                ? "Quản trị hệ thống · " + name
                                : "Quản trị hệ thống");
                    } else {
                        tvAdminSub.setText("Quản trị hệ thống");
                    }
                }));

        // Đếm tổng số sinh viên đang hoạt động
        listeners.add(db.collection(Constants.COL_USERS)
                .whereEqualTo("role", Constants.ROLE_STUDENT)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null || snapshots == null) return;
                    int activeCount = 0;
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        if (!Boolean.FALSE.equals(doc.getBoolean("active"))) {
                            activeCount++;
                        }
                    }
                    tvStatStudents.setText(String.valueOf(activeCount));
                }));

        // Đếm số minh chứng chờ duyệt
        listeners.add(db.collection(Constants.COL_EVIDENCES)
                .whereEqualTo("status", Constants.EVIDENCE_STATUS_PENDING)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null || snapshots == null) return;
                    tvStatEvidences.setText(String.valueOf(snapshots.size()));
                }));

        // Đếm số khiếu nại chờ xử lý
        listeners.add(db.collection(Constants.COL_COMPLAINTS)
                .whereEqualTo("status", Constants.COMPLAINT_STATUS_PENDING)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null || snapshots == null) return;
                    tvStatComplaints.setText(String.valueOf(snapshots.size()));
                }));
    }

    // Hủy các listeners khi Activity bị hủy
    @Override
    protected void onDestroy() {
        super.onDestroy();
        for (ListenerRegistration reg : listeners) {
            reg.remove();
        }
        listeners.clear();
    }
}
