package com.example.drlapp.ui.admin;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.models.Event;
import com.example.drlapp.models.Evidence;
import com.example.drlapp.models.Semester;
import com.example.drlapp.models.User;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.NotificationHelper;
import com.example.drlapp.utils.ScoreHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Màn hình duyệt minh chứng ngoài trường & duyệt cộng điểm sự kiện hàng loạt
public class ApproveProofsActivity extends AppCompatActivity {

    // Khai báo View giao diện
    private RecyclerView rvContent;
    private TextView tvEmpty;
    private ProgressBar progressBar;

    // Khai báo kết nối Firestore
    private FirebaseFirestore db;

    // Khai báo danh sách và Adapter cho 2 tab
    private final List<Evidence> pendingEvidences = new ArrayList<>();
    private final List<EventProposalAdapter.ProposalItem> eventProposals = new ArrayList<>();

    private EvidenceAdminAdapter evidenceAdapter;
    private EventProposalAdapter proposalAdapter;

    private int currentTab = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_approve_proofs);

        // Khởi tạo Firebase
        db = FirebaseFirestore.getInstance();

        // Cấu hình Toolbar
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        // Ánh xạ View
        rvContent = findViewById(R.id.rvContent);
        tvEmpty = findViewById(R.id.tvEmpty);
        progressBar = findViewById(R.id.progressBar);
        rvContent.setLayoutManager(new LinearLayoutManager(this));

        // Khởi tạo Adapter cho Minh chứng
        evidenceAdapter = new EvidenceAdminAdapter(pendingEvidences,
                new EvidenceAdminAdapter.OnEvidenceActionListener() {
                    @Override
                    public void onViewImage(Evidence evidence) {
                        openImageUrl(evidence.getImageUrl());
                    }

                    @Override
                    public void onApprove(Evidence evidence) {
                        approveEvidence(evidence);
                    }

                    @Override
                    public void onReject(Evidence evidence) {
                        showRejectDialog(evidence);
                    }
                });

        // Khởi tạo Adapter cho Đề xuất sự kiện
        proposalAdapter = new EventProposalAdapter(eventProposals, this::confirmApproveEventBatch);

        // Lắng nghe sự kiện chuyển Tab
        TabLayout tabLayout = findViewById(R.id.tabLayout);
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                currentTab = tab.getPosition();
                loadCurrentTab();
            }

            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        // Tải dữ liệu tab mặc định
        loadCurrentTab();
    }

    // Tải dữ liệu tương ứng với Tab đang chọn
    private void loadCurrentTab() {
        if (currentTab == 0) {
            rvContent.setAdapter(evidenceAdapter);
            loadPendingEvidences();
        } else {
            rvContent.setAdapter(proposalAdapter);
            loadEventProposals();
        }
    }

    // TAB 1: Minh chứng ngoài trường

    // Tải danh sách minh chứng đang chờ duyệt
    private void loadPendingEvidences() {
        progressBar.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);

        db.collection(Constants.COL_EVIDENCES)
                .whereEqualTo("status", Constants.EVIDENCE_STATUS_PENDING)
                .get()
                .addOnSuccessListener(snapshots -> {
                    progressBar.setVisibility(View.GONE);
                    pendingEvidences.clear();
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        Evidence e = doc.toObject(Evidence.class);
                        if (e != null) {
                            e.setId(doc.getId());
                            pendingEvidences.add(e);
                        }
                    }
                    evidenceAdapter.notifyDataSetChanged();
                    tvEmpty.setText("Không có minh chứng nào đang chờ duyệt.");
                    tvEmpty.setVisibility(pendingEvidences.isEmpty() ? View.VISIBLE : View.GONE);
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    toast("Lỗi tải minh chứng: " + e.getMessage());
                });
    }

    // Duyệt minh chứng ngoài trường
    private void approveEvidence(Evidence evidence) {
        progressBar.setVisibility(View.VISIBLE);
        db.collection(Constants.COL_EVIDENCES)
                .document(evidence.getId())
                .update("status", Constants.EVIDENCE_STATUS_APPROVED, "rejectReason", "")
                .addOnSuccessListener(unused -> {
                    syncStudentScore(evidence.getStudentUid(), evidence.getSemesterId());
                    NotificationHelper.sendInAppNotification(
                            evidence.getStudentUid(),
                            "Minh chứng đã được duyệt",
                            "Minh chứng \"" + evidence.getTitle() + "\" đã được duyệt cộng +" + evidence.getPoints() + " điểm.",
                            "EVIDENCE");
                    toast("Đã duyệt minh chứng");
                    loadPendingEvidences();
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    toast("Lỗi duyệt: " + e.getMessage());
                });
    }

    // Hiển thị hộp thoại nhập lý do từ chối minh chứng
    private void showRejectDialog(Evidence evidence) {
        EditText edtReason = new EditText(this);
        edtReason.setHint("Nhập lý do từ chối...");
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        edtReason.setPadding(pad, pad, pad, pad);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Từ chối minh chứng")
                .setView(edtReason)
                .setPositiveButton("Xác nhận", (d, w) -> {
                    String reason = edtReason.getText().toString().trim();
                    if (TextUtils.isEmpty(reason)) {
                        toast("Vui lòng nhập lý do từ chối");
                        return;
                    }
                    progressBar.setVisibility(View.VISIBLE);
                    db.collection(Constants.COL_EVIDENCES)
                            .document(evidence.getId())
                            .update("status", Constants.EVIDENCE_STATUS_REJECTED, "rejectReason", reason)
                            .addOnSuccessListener(unused -> {
                                NotificationHelper.sendInAppNotification(
                                        evidence.getStudentUid(),
                                        "Minh chứng bị từ chối",
                                        "Minh chứng \"" + evidence.getTitle() + "\" bị từ chối. Lý do: " + reason,
                                        "EVIDENCE");
                                toast("Đã từ chối minh chứng");
                                loadPendingEvidences();
                            })
                            .addOnFailureListener(e -> {
                                progressBar.setVisibility(View.GONE);
                                toast("Lỗi: " + e.getMessage());
                            });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    // Mở liên kết ảnh minh chứng
    private void openImageUrl(String url) {
        if (TextUtils.isEmpty(url)) return;
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            toast("Không thể mở ảnh minh chứng");
        }
    }

    // TAB 2: Đề xuất sự kiện

    // Tải danh sách các sự kiện có sinh viên điểm danh chờ duyệt cộng điểm
    private void loadEventProposals() {
        progressBar.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);

        db.collection(Constants.COL_REGISTRATIONS)
                .whereEqualTo("status", Constants.REG_STATUS_ATTENDED)
                .get()
                .addOnSuccessListener(regSnaps -> {
                    Map<String, Integer> attendedByEvent = new HashMap<>();
                    for (DocumentSnapshot doc : regSnaps.getDocuments()) {
                        Boolean approved = doc.getBoolean("pointsApproved");
                        if (Boolean.TRUE.equals(approved)) continue;
                        String eventId = doc.getString("eventId");
                        if (eventId != null) {
                            attendedByEvent.put(eventId, attendedByEvent.getOrDefault(eventId, 0) + 1);
                        }
                    }

                    if (attendedByEvent.isEmpty()) {
                        progressBar.setVisibility(View.GONE);
                        eventProposals.clear();
                        proposalAdapter.notifyDataSetChanged();
                        tvEmpty.setText("Không có sự kiện nào chờ duyệt cộng điểm.");
                        tvEmpty.setVisibility(View.VISIBLE);
                        return;
                    }

                    db.collection(Constants.COL_EVENTS).get()
                            .addOnSuccessListener(evSnaps -> {
                                progressBar.setVisibility(View.GONE);
                                eventProposals.clear();
                                for (DocumentSnapshot doc : evSnaps.getDocuments()) {
                                    Integer count = attendedByEvent.get(doc.getId());
                                    if (count != null && count > 0) {
                                        Event ev = doc.toObject(Event.class);
                                        if (ev != null) {
                                            ev.setId(doc.getId());
                                            eventProposals.add(new EventProposalAdapter.ProposalItem(ev, count));
                                        }
                                    }
                                }
                                proposalAdapter.notifyDataSetChanged();
                                tvEmpty.setText("Không có sự kiện nào chờ duyệt cộng điểm.");
                                tvEmpty.setVisibility(eventProposals.isEmpty() ? View.VISIBLE : View.GONE);
                            })
                            .addOnFailureListener(e -> {
                                progressBar.setVisibility(View.GONE);
                                toast("Lỗi tải sự kiện: " + e.getMessage());
                            });
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    toast("Lỗi tải danh sách điểm danh: " + e.getMessage());
                });
    }

    // Xác nhận duyệt cộng điểm hàng loạt cho sự kiện
    private void confirmApproveEventBatch(EventProposalAdapter.ProposalItem item) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Duyệt cộng điểm hàng loạt")
                .setMessage("Xác nhận cộng điểm cho " + item.attendedCount
                        + " sinh viên đã tham gia sự kiện \"" + item.event.getTitle() + "\"?")
                .setPositiveButton("Duyệt ngay", (d, w) -> executeBatchApprove(item.event))
                .setNegativeButton("Hủy", null)
                .show();
    }

    // Thực thi duyệt cộng điểm hàng loạt bằng WriteBatch
    private void executeBatchApprove(Event event) {
        progressBar.setVisibility(View.VISIBLE);
        db.collection(Constants.COL_REGISTRATIONS)
                .whereEqualTo("eventId", event.getId())
                .whereEqualTo("status", Constants.REG_STATUS_ATTENDED)
                .get()
                .addOnSuccessListener(snapshots -> {
                    WriteBatch batch = db.batch();
                    List<String> studentUids = new ArrayList<>();

                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        batch.update(doc.getReference(), "pointsApproved", true);
                        String uid = doc.getString("studentUid");
                        if (uid != null && !studentUids.contains(uid)) {
                            studentUids.add(uid);
                        }
                    }
                    batch.update(db.collection(Constants.COL_EVENTS).document(event.getId()),
                            "pointsApproved", true);

                    batch.commit()
                            .addOnSuccessListener(unused -> {
                                for (String uid : studentUids) {
                                    if (event.getSemesterId() != null) {
                                        syncStudentScore(uid, event.getSemesterId());
                                    }
                                    NotificationHelper.sendInAppNotification(
                                            uid,
                                            "Đã cộng điểm sự kiện",
                                            "Bạn đã được duyệt cộng điểm tham gia sự kiện \"" + event.getTitle() + "\".",
                                            "EVENT");
                                }
                                toast("Đã duyệt cộng điểm cho " + studentUids.size() + " sinh viên");
                                loadEventProposals();
                            })
                            .addOnFailureListener(e -> {
                                progressBar.setVisibility(View.GONE);
                                toast("Lỗi WriteBatch: " + e.getMessage());
                            });
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    toast("Lỗi: " + e.getMessage());
                });
    }

    // Hiển thị thông báo Toast
    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    // Đồng bộ lại điểm ĐRL/CTXH của sinh viên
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
}
