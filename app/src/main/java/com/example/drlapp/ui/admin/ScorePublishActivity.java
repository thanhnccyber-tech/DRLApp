package com.example.drlapp.ui.admin;

import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.models.Semester;
import com.example.drlapp.models.User;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.NotificationHelper;
import com.example.drlapp.utils.ScoreHelper;
import com.example.drlapp.utils.UiHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Màn hình công bố điểm dự kiến, xử lý khiếu nại & chốt sổ học kỳ
public class ScorePublishActivity extends AppCompatActivity {

    // Khai báo hằng số trạng thái
    private static final String STATUS_OPEN = Constants.SEMESTER_STATUS_OPEN;
    private static final String STATUS_PROVISIONAL = Constants.SEMESTER_STATUS_PROVISIONAL;
    private static final String STATUS_FINAL = Constants.SEMESTER_STATUS_FINAL;

    // Khai báo View giao diện
    private Spinner spinnerSemester;
    private TextView tvSemesterStatus, tvComplaintHeader, tvEmpty;
    private MaterialButton btnPublishProvisional, btnLockFinal;
    private ProgressBar progressBar;

    // Khai báo kết nối Firestore và danh sách dữ liệu
    private FirebaseFirestore db;
    private final List<Semester> semesters = new ArrayList<>();
    private final List<String> semesterStatuses = new ArrayList<>();
    private final List<ComplaintAdminAdapter.ComplaintItem> complaints = new ArrayList<>();
    private ComplaintAdminAdapter adapter;

    private int selectedIndex = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_score_publish);

        // Khởi tạo Firebase
        db = FirebaseFirestore.getInstance();

        // Cấu hình Toolbar
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        // Ánh xạ View giao diện
        spinnerSemester = findViewById(R.id.spinnerSemester);
        tvSemesterStatus = findViewById(R.id.tvSemesterStatus);
        tvComplaintHeader = findViewById(R.id.tvComplaintHeader);
        btnPublishProvisional = findViewById(R.id.btnPublishProvisional);
        btnLockFinal = findViewById(R.id.btnLockFinal);
        tvEmpty = findViewById(R.id.tvEmpty);
        progressBar = findViewById(R.id.progressBar);

        // Cấu hình RecyclerView danh sách khiếu nại
        RecyclerView rv = findViewById(R.id.rvComplaints);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ComplaintAdminAdapter(complaints, new ComplaintAdminAdapter.OnComplaintActionListener() {
            @Override
            public void onAccept(ComplaintAdminAdapter.ComplaintItem item) {
                showAcceptDialog(item);
            }

            @Override
            public void onReject(ComplaintAdminAdapter.ComplaintItem item) {
                showRejectDialog(item);
            }
        });
        rv.setAdapter(adapter);

        // Sự kiện chuyển trạng thái học kỳ
        btnPublishProvisional.setOnClickListener(v -> confirmChangeSemesterStatus(STATUS_PROVISIONAL));
        btnLockFinal.setOnClickListener(v -> confirmChangeSemesterStatus(STATUS_FINAL));

        // Tải danh sách học kỳ
        loadSemesters();
    }

    // Tải danh sách học kỳ từ Firestore
    private void loadSemesters() {
        progressBar.setVisibility(View.VISIBLE);
        db.collection(Constants.COL_SEMESTERS).get()
                .addOnSuccessListener(snapshots -> {
                    semesters.clear();
                    semesterStatuses.clear();
                    List<String> labels = new ArrayList<>();
                    int activeIdx = 0;

                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        Semester s = doc.toObject(Semester.class);
                        if (s != null) {
                            s.setId(doc.getId());
                            if (s.isActive()) activeIdx = semesters.size();
                            semesters.add(s);
                            String st = doc.getString("scoreStatus");
                            if (TextUtils.isEmpty(st)) st = doc.getString("status");
                            semesterStatuses.add(TextUtils.isEmpty(st) ? STATUS_OPEN : st);
                            labels.add(s.getName() != null ? s.getName() : s.getId());
                        }
                    }

                    if (semesters.isEmpty()) {
                        progressBar.setVisibility(View.GONE);
                        toast("Chưa có học kỳ nào.");
                        return;
                    }

                    ArrayAdapter<String> spAdapter = new ArrayAdapter<>(
                            this, android.R.layout.simple_spinner_item, labels);
                    spAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    spinnerSemester.setAdapter(spAdapter);
                    spinnerSemester.setSelection(activeIdx);

                    spinnerSemester.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                        @Override
                        public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                            selectedIndex = pos;
                            updateStatusUi();
                            loadPendingComplaints(semesters.get(pos).getId());
                        }

                        @Override
                        public void onNothingSelected(AdapterView<?> parent) {}
                    });
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    toast("Lỗi tải học kỳ: " + e.getMessage());
                });
    }

    // Cập nhật trạng thái hiển thị của học kỳ lên UI
    private void updateStatusUi() {
        if (selectedIndex < 0 || selectedIndex >= semesterStatuses.size()) return;
        String status = semesterStatuses.get(selectedIndex);

        if (STATUS_FINAL.equalsIgnoreCase(status)) {
            tvSemesterStatus.setText("Đã chốt sổ chính thức");
            UiHelper.pill(tvSemesterStatus, UiHelper.PILL_GREEN);
            btnPublishProvisional.setEnabled(false);
            btnLockFinal.setEnabled(false);
        } else if (STATUS_PROVISIONAL.equalsIgnoreCase(status)) {
            tvSemesterStatus.setText("Đã công bố dự kiến");
            UiHelper.pill(tvSemesterStatus, UiHelper.PILL_ORANGE);
            btnPublishProvisional.setEnabled(false);
            btnLockFinal.setEnabled(true);
        } else {
            tvSemesterStatus.setText("Đang mở");
            UiHelper.pill(tvSemesterStatus, UiHelper.PILL_BLUE);
            btnPublishProvisional.setEnabled(true);
            btnLockFinal.setEnabled(true);
        }
    }

    // Hộp thoại xác nhận chuyển trạng thái học kỳ
    private void confirmChangeSemesterStatus(String targetStatus) {
        if (selectedIndex < 0 || selectedIndex >= semesters.size()) return;
        Semester sem = semesters.get(selectedIndex);
        String title = STATUS_FINAL.equals(targetStatus) ? "Chốt sổ chính thức" : "Công bố điểm dự kiến";
        String msg = STATUS_FINAL.equals(targetStatus)
                ? "Sau khi chốt sổ, điểm của học kỳ \"" + sem.getName() + "\" sẽ được khóa. Tiếp tục?"
                : "Công bố điểm dự kiến cho học kỳ \"" + sem.getName() + "\" để sinh viên kiểm tra và khiếu nại?";

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(msg)
                .setPositiveButton("Xác nhận", (d, w) -> {
                    progressBar.setVisibility(View.VISIBLE);
                    Map<String, Object> updates = new HashMap<>();
                    updates.put("scoreStatus", targetStatus);
                    updates.put("status", targetStatus);

                    db.collection(Constants.COL_SEMESTERS).document(sem.getId())
                            .update(updates)
                            .addOnSuccessListener(unused -> {
                                progressBar.setVisibility(View.GONE);
                                semesterStatuses.set(selectedIndex, targetStatus);
                                updateStatusUi();
                                toast("Đã cập nhật trạng thái học kỳ");
                            })
                            .addOnFailureListener(e -> {
                                progressBar.setVisibility(View.GONE);
                                toast("Lỗi cập nhật: " + e.getMessage());
                            });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    // Tải danh sách khiếu nại đang chờ xử lý của học kỳ
    private void loadPendingComplaints(String semesterId) {
        progressBar.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);

        db.collection(Constants.COL_COMPLAINTS)
                .whereEqualTo("semesterId", semesterId)
                .whereEqualTo("status", Constants.COMPLAINT_STATUS_PENDING)
                .get()
                .addOnSuccessListener(snapshots -> {
                    progressBar.setVisibility(View.GONE);
                    complaints.clear();
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        String uid = doc.getString("studentUid");
                        String studentId = doc.getString("studentId");
                        String fullName = doc.getString("fullName");
                        String targetType = doc.getString("targetType");
                        String targetLabel = doc.getString("targetLabel");
                        String reason = doc.getString("reason");
                        if (TextUtils.isEmpty(reason)) reason = doc.getString("content");
                        complaints.add(new ComplaintAdminAdapter.ComplaintItem(
                                doc.getId(), uid, studentId, fullName, semesterId, targetType, targetLabel, reason));
                    }
                    adapter.notifyDataSetChanged();
                    tvComplaintHeader.setText("Khiếu nại đang chờ xử lý (" + complaints.size() + ")");
                    tvEmpty.setVisibility(complaints.isEmpty() ? View.VISIBLE : View.GONE);
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    toast("Lỗi tải khiếu nại: " + e.getMessage());
                });
    }

    // Hộp thoại chấp nhận khiếu nại và điều chỉnh điểm
    private void showAcceptDialog(ComplaintAdminAdapter.ComplaintItem item) {
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(pad, pad, pad, pad);

        EditText edtPoints = new EditText(this);
        edtPoints.setHint("Số điểm ĐRL cộng thêm (VD: 5)");
        edtPoints.setInputType(InputType.TYPE_CLASS_NUMBER);
        container.addView(edtPoints);

        EditText edtReply = new EditText(this);
        edtReply.setHint("Phản hồi của Admin...");
        container.addView(edtReply);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Chấp nhận khiếu nại")
                .setView(container)
                .setPositiveButton("Xác nhận", (d, w) -> {
                    int addPoints = 0;
                    String ptsStr = edtPoints.getText().toString().trim();
                    if (!TextUtils.isEmpty(ptsStr)) {
                        try {
                            addPoints = Integer.parseInt(ptsStr);
                        } catch (NumberFormatException ignored) {}
                    }
                    String reply = edtReply.getText().toString().trim();
                    if (TextUtils.isEmpty(reply)) reply = "Đã tiếp nhận và điều chỉnh điểm.";

                    executeAcceptComplaint(item, addPoints, reply);
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    // Thực thi chấp nhận khiếu nại bằng WriteBatch
    private void executeAcceptComplaint(ComplaintAdminAdapter.ComplaintItem item, int addPoints, String reply) {
        progressBar.setVisibility(View.VISIBLE);
        WriteBatch batch = db.batch();

        DocumentReference complaintRef = db.collection(Constants.COL_COMPLAINTS).document(item.id);
        batch.update(complaintRef, "status", Constants.COMPLAINT_STATUS_ACCEPTED, "adminReply", reply);

        if (addPoints > 0) {
            DocumentReference evRef = db.collection(Constants.COL_EVIDENCES).document();
            Map<String, Object> adjEvidence = new HashMap<>();
            adjEvidence.put("id", evRef.getId());
            adjEvidence.put("studentUid", item.studentUid);
            adjEvidence.put("semesterId", item.semesterId);
            adjEvidence.put("title", "Điều chỉnh điểm từ khiếu nại");
            adjEvidence.put("description", reply);
            adjEvidence.put("points", addPoints);
            adjEvidence.put("status", Constants.EVIDENCE_STATUS_APPROVED);
            adjEvidence.put("createdAt", System.currentTimeMillis());
            batch.set(evRef, adjEvidence);
        }

        batch.commit()
                .addOnSuccessListener(unused -> {
                    syncStudentScore(item.studentUid, item.semesterId);
                    NotificationHelper.sendInAppNotification(
                            item.studentUid,
                            "Khiếu nại được chấp nhận",
                            "Admin phản hồi: " + reply + (addPoints > 0 ? " (Điều chỉnh +" + addPoints + " điểm)" : ""),
                            "COMPLAINT");
                    toast("Đã chấp nhận khiếu nại");
                    loadPendingComplaints(item.semesterId);
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    toast("Lỗi xử lý: " + e.getMessage());
                });
    }

    // Hộp thoại từ chối khiếu nại
    private void showRejectDialog(ComplaintAdminAdapter.ComplaintItem item) {
        EditText edtReply = new EditText(this);
        edtReply.setHint("Nhập lý do từ chối khiếu nại...");
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        edtReply.setPadding(pad, pad, pad, pad);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Từ chối khiếu nại")
                .setView(edtReply)
                .setPositiveButton("Xác nhận", (d, w) -> {
                    String reply = edtReply.getText().toString().trim();
                    if (TextUtils.isEmpty(reply)) {
                        toast("Vui lòng nhập lý do từ chối");
                        return;
                    }
                    progressBar.setVisibility(View.VISIBLE);
                    db.collection(Constants.COL_COMPLAINTS).document(item.id)
                            .update("status", Constants.COMPLAINT_STATUS_REJECTED, "adminReply", reply)
                            .addOnSuccessListener(unused -> {
                                NotificationHelper.sendInAppNotification(
                                        item.studentUid,
                                        "Khiếu nại bị từ chối",
                                        "Admin phản hồi: " + reply,
                                        "COMPLAINT");
                                toast("Đã từ chối khiếu nại");
                                loadPendingComplaints(item.semesterId);
                            })
                            .addOnFailureListener(e -> {
                                progressBar.setVisibility(View.GONE);
                                toast("Lỗi: " + e.getMessage());
                            });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    // Đồng bộ lại bảng điểm của sinh viên
    private void syncStudentScore(String studentUid, String semesterId) {
        if (TextUtils.isEmpty(studentUid) || TextUtils.isEmpty(semesterId)) return;

        db.collection(Constants.COL_USERS).document(studentUid).get()
                .addOnSuccessListener(userDoc -> {
                    User user = userDoc.toObject(User.class);
                    if (user == null) return;
                    user.setUid(userDoc.getId());

                    db.collection(Constants.COL_SEMESTERS).document(semesterId).get()
                            .addOnSuccessListener(semDoc -> {
                                Semester sem = semDoc.toObject(Semester.class);
                                if (sem == null) return;
                                sem.setId(semDoc.getId());
                                ScoreHelper.loadAndSync(user, sem, null);
                            });
                });
    }

    // Hiển thị Toast
    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
