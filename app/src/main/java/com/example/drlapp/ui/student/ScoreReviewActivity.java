package com.example.drlapp.ui.student;

import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.drlapp.R;
import com.example.drlapp.models.Complaint;
import com.example.drlapp.models.Criterion;
import com.example.drlapp.models.Semester;
import com.example.drlapp.models.User;
import com.example.drlapp.utils.CloudinaryHelper;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.ScoreHelper;
import com.example.drlapp.utils.SemesterHelper;
import com.example.drlapp.utils.UiHelper;
import com.example.drlapp.utils.UserSession;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Màn hình kiểm tra, xác nhận bảng điểm và gửi khiếu nại điểm số
public class ScoreReviewActivity extends AppCompatActivity {

    // Khai báo Hằng số Intent Extra
    public static final String EXTRA_SEMESTER_ID = "extra_semester_id";

    // Khai báo View giao diện
    private MaterialAutoCompleteTextView dropSemester, dropTarget;
    private TextView tvTotal, tvGrade, tvCtxhNote, tvStatus, tvStateMessage, tvEmptyComplaints, btnAttach;
    private TextInputLayout tilReason;
    private TextInputEditText edtReason;
    private ImageView imgAttach;
    private MaterialButton btnConfirm, btnSubmitComplaint, btnRemoveAttach;
    private View layoutComplaintForm;
    private ProgressBar progressBar;

    // Khai báo danh sách và Adapter khiếu nại
    private final List<Semester> semesters = new ArrayList<>();
    private final List<Criterion> criteria = new ArrayList<>();
    private final List<Complaint> complaints = new ArrayList<>();
    private ComplaintAdapter complaintAdapter;

    // Khai báo dữ liệu người dùng và học kỳ
    private User user;
    private Semester selectedSemester;
    private ScoreHelper.Result lastResult;
    private boolean confirmed = false;
    private int selectedTarget = -1;
    private Uri attachUri;
    private ListenerRegistration complaintListener;
    private int loadToken = 0;

    // Launcher chọn ảnh đính kèm
    private final ActivityResultLauncher<String> pickImage =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri == null) return;
                attachUri = uri;
                imgAttach.setVisibility(View.VISIBLE);
                btnAttach.setVisibility(View.GONE);
                btnRemoveAttach.setVisibility(View.VISIBLE);
                Glide.with(this).load(uri).into(imgAttach);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_score_review);

        // Cấu hình Toolbar
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        // Ánh xạ View giao diện
        dropSemester = findViewById(R.id.dropSemester);
        dropTarget = findViewById(R.id.dropTarget);
        tvTotal = findViewById(R.id.tvTotal);
        tvGrade = findViewById(R.id.tvGrade);
        tvCtxhNote = findViewById(R.id.tvCtxhNote);
        tvStatus = findViewById(R.id.tvStatus);
        tvStateMessage = findViewById(R.id.tvStateMessage);
        tvEmptyComplaints = findViewById(R.id.tvEmptyComplaints);
        btnAttach = findViewById(R.id.btnAttach);
        tilReason = findViewById(R.id.tilReason);
        edtReason = findViewById(R.id.edtReason);
        imgAttach = findViewById(R.id.imgAttach);
        btnConfirm = findViewById(R.id.btnConfirm);
        btnSubmitComplaint = findViewById(R.id.btnSubmitComplaint);
        btnRemoveAttach = findViewById(R.id.btnRemoveAttach);
        layoutComplaintForm = findViewById(R.id.layoutComplaintForm);
        progressBar = findViewById(R.id.progressBar);

        // Cấu hình RecyclerView khiếu nại
        RecyclerView rv = findViewById(R.id.rvComplaints);
        rv.setLayoutManager(new LinearLayoutManager(this));
        complaintAdapter = new ComplaintAdapter(complaints);
        rv.setAdapter(complaintAdapter);

        // Sự kiện các nút bấm
        btnAttach.setOnClickListener(v -> pickImage.launch("image/*"));
        btnRemoveAttach.setOnClickListener(v -> clearAttachment());
        btnConfirm.setOnClickListener(v -> confirmScores());
        btnSubmitComplaint.setOnClickListener(v -> submitComplaint());

        // Tải thông tin người dùng
        UserSession.load(new UserSession.Callback() {
            @Override
            public void onLoaded(User u) {
                user = u;
                listenComplaints();
                loadSemesters();
            }

            @Override
            public void onError(String message) {
                toast(message);
            }
        });
    }

    // Tải dữ liệu

    // Tải danh sách học kỳ
    private void loadSemesters() {
        SemesterHelper.loadAll(new SemesterHelper.Callback() {
            @Override
            public void onLoaded(List<Semester> list) {
                semesters.clear();
                semesters.addAll(list);
                String wanted = getIntent().getStringExtra(EXTRA_SEMESTER_ID);
                selectedSemester = null;
                for (Semester s : list) {
                    if (s.getId().equals(wanted)) selectedSemester = s;
                }
                if (selectedSemester == null) selectedSemester = SemesterHelper.pickDefault(list);

                List<String> labels = new ArrayList<>();
                for (Semester s : list) labels.add(s.toString());
                UiHelper.bindDropdown(dropSemester, labels, list.indexOf(selectedSemester), pos -> {
                    selectedSemester = semesters.get(pos);
                    loadSemesterData();
                });
                loadSemesterData();
            }

            @Override
            public void onError(String message) {
                toast(message);
            }
        });
    }

    // Tải dữ liệu bảng điểm học kỳ được chọn
    private void loadSemesterData() {
        if (selectedSemester == null) {
            renderState();
            return;
        }
        final int token = ++loadToken;
        confirmed = false;
        lastResult = null;
        renderState();

        FirebaseFirestore.getInstance().collection(Constants.COL_CONFIRMATIONS)
                .document(selectedSemester.getId() + "_" + user.getUid()).get()
                .addOnSuccessListener(doc -> {
                    if (token != loadToken) return;
                    confirmed = doc.exists();
                    renderState();
                });

        ScoreHelper.loadAndSync(user, selectedSemester, new ScoreHelper.Callback() {
            @Override
            public void onResult(ScoreHelper.Result r) {
                if (token != loadToken) return;
                lastResult = r;
                criteria.clear();
                criteria.addAll(r.criteria);
                bindTargetDropdown();
                renderState();
            }

            @Override
            public void onError(String message) {
                toast(message);
            }
        });
    }

    // Bơm danh sách tiêu chí/mục khiếu nại vào Dropdown
    private void bindTargetDropdown() {
        selectedTarget = -1;
        List<String> labels = new ArrayList<>();
        for (Criterion c : criteria) labels.add("ĐRL · " + c.getCode() + " - " + c.getName());
        labels.add("Điểm CTXH");
        UiHelper.bindDropdown(dropTarget, labels, -1, pos -> selectedTarget = pos);
    }

    // Lắng nghe danh sách khiếu nại của sinh viên
    private void listenComplaints() {
        complaintListener = FirebaseFirestore.getInstance().collection(Constants.COL_COMPLAINTS)
                .whereEqualTo("studentUid", user.getUid())
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null || snapshots == null) return;
                    complaints.clear();
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        Complaint c = doc.toObject(Complaint.class);
                        if (c != null) {
                            c.setId(doc.getId());
                            complaints.add(c);
                        }
                    }
                    complaints.sort((a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
                    complaintAdapter.notifyDataSetChanged();
                    tvEmptyComplaints.setVisibility(complaints.isEmpty() ? View.VISIBLE : View.GONE);
                });
    }

    // Hiển thị trạng thái

    private boolean isProvisional() {
        return selectedSemester != null
                && Constants.SEMESTER_STATUS_PROVISIONAL.equals(selectedSemester.getStatus());
    }

    private boolean hasPendingComplaint() {
        if (selectedSemester == null) return false;
        for (Complaint c : complaints) {
            if (selectedSemester.getId().equals(c.getSemesterId())
                    && Constants.COMPLAINT_STATUS_PENDING.equals(c.getStatus())) {
                return true;
            }
        }
        return false;
    }

    // Cập nhật trạng thái hiển thị giao diện
    private void renderState() {
        if (lastResult != null) {
            tvTotal.setText(String.valueOf(lastResult.drlTotal));
            tvGrade.setText("Xếp loại: " + ScoreHelper.grade(lastResult.drlTotal));
            tvCtxhNote.setText("CTXH tích lũy: " + lastResult.ctxhTotal + "/" + Constants.CTXH_REQUIRED_POINTS);
        } else {
            tvTotal.setText("--");
            tvGrade.setText("Xếp loại: --");
            tvCtxhNote.setText("");
        }

        tvStatus.setText(SemesterHelper.statusLabel(selectedSemester));
        boolean provisional = isProvisional();
        UiHelper.pill(tvStatus, provisional ? UiHelper.PILL_ORANGE
                : selectedSemester != null && Constants.SEMESTER_STATUS_FINAL.equals(selectedSemester.getStatus())
                ? UiHelper.PILL_GREEN : UiHelper.PILL_GREY);

        boolean canAct = provisional && !confirmed && lastResult != null;
        if (selectedSemester == null) {
            tvStateMessage.setText("Chưa có học kỳ nào trên hệ thống.");
        } else if (!provisional) {
            tvStateMessage.setText(Constants.SEMESTER_STATUS_FINAL.equals(selectedSemester.getStatus())
                    ? "Bảng điểm học kỳ này đã được công bố chính thức, không thể xác nhận hay khiếu nại nữa."
                    : "Học kỳ này chưa công bố dự kiến. Bạn chỉ xác nhận hoặc khiếu nại được khi bảng điểm ở trạng thái công bố dự kiến.");
        } else if (confirmed) {
            tvStateMessage.setText("Bạn đã xác nhận bảng điểm học kỳ này.");
        } else {
            tvStateMessage.setText("Hãy kiểm tra bảng điểm. Nếu đúng, bấm xác nhận; nếu thiếu hoặc sai điểm, gửi khiếu nại kèm minh chứng.");
        }

        btnConfirm.setVisibility(canAct ? View.VISIBLE : View.GONE);
        layoutComplaintForm.setVisibility(canAct ? View.VISIBLE : View.GONE);
    }

    // Xác nhận bảng điểm

    // Hộp thoại xác nhận bảng điểm
    private void confirmScores() {
        if (lastResult == null || selectedSemester == null) return;
        if (hasPendingComplaint()) {
            toast("Bạn đang có khiếu nại chờ xử lý. Hãy chờ kết quả trước khi xác nhận bảng điểm.");
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle("Xác nhận bảng điểm")
                .setMessage("Điểm rèn luyện " + lastResult.drlTotal + " (" + ScoreHelper.grade(lastResult.drlTotal)
                        + "). Sau khi xác nhận bạn không thể khiếu nại học kỳ này nữa. Tiếp tục?")
                .setPositiveButton("Xác nhận", (d, w) -> doConfirm())
                .setNegativeButton("Xem lại", null)
                .show();
    }

    // Lưu phiếu xác nhận bảng điểm lên Firestore
    private void doConfirm() {
        Map<String, Object> data = new HashMap<>();
        data.put("semesterId", selectedSemester.getId());
        data.put("studentUid", user.getUid());
        data.put("studentId", user.getStudentId());
        data.put("fullName", user.getFullName());
        data.put("className", user.getClassName());
        data.put("faculty", user.getFaculty());
        data.put("drlTotal", lastResult.drlTotal);
        data.put("ctxhTotal", lastResult.ctxhTotal);
        data.put("confirmedAt", System.currentTimeMillis());

        btnConfirm.setEnabled(false);
        FirebaseFirestore.getInstance().collection(Constants.COL_CONFIRMATIONS)
                .document(selectedSemester.getId() + "_" + user.getUid())
                .set(data)
                .addOnSuccessListener(unused -> {
                    btnConfirm.setEnabled(true);
                    confirmed = true;
                    renderState();
                    toast("Đã xác nhận bảng điểm.");
                })
                .addOnFailureListener(e -> {
                    btnConfirm.setEnabled(true);
                    toast("Lỗi xác nhận: " + e.getMessage());
                });
    }

    // Khiếu nại điểm số

    // Thực hiện gửi khiếu nại
    private void submitComplaint() {
        tilReason.setError(null);
        String reason = edtReason.getText() != null ? edtReason.getText().toString().trim() : "";
        if (selectedTarget < 0) {
            toast("Vui lòng chọn mục khiếu nại.");
            return;
        }
        if (TextUtils.isEmpty(reason)) {
            tilReason.setError("Vui lòng nhập lý do khiếu nại");
            return;
        }
        setSubmitting(true);
        if (attachUri == null) {
            saveComplaint(reason, null);
            return;
        }
        CloudinaryHelper.uploadImage(this, attachUri, new CloudinaryHelper.UploadCallback() {
            @Override
            public void onSuccess(String imageUrl) {
                saveComplaint(reason, imageUrl);
            }

            @Override
            public void onError(String message) {
                setSubmitting(false);
                toast(message);
            }
        });
    }

    // Lưu đơn khiếu nại lên Firestore
    private void saveComplaint(String reason, String imageUrl) {
        Complaint c = new Complaint();
        c.setStudentUid(user.getUid());
        c.setStudentId(user.getStudentId());
        c.setFullName(user.getFullName());
        c.setClassName(user.getClassName());
        c.setFaculty(user.getFaculty());
        c.setSemesterId(selectedSemester.getId());
        c.setSemesterName(selectedSemester.getName());
        c.setReason(reason);
        c.setImageUrl(imageUrl);
        c.setStatus(Constants.COMPLAINT_STATUS_PENDING);
        c.setCreatedAt(System.currentTimeMillis());

        if (selectedTarget < criteria.size()) {
            Criterion cr = criteria.get(selectedTarget);
            c.setTargetType(Constants.POINT_TYPE_DRL);
            c.setCriterionId(cr.getId());
            c.setTargetLabel("ĐRL · " + cr.getCode() + " - " + cr.getName());
        } else {
            c.setTargetType(Constants.POINT_TYPE_CTXH);
            c.setTargetLabel("Điểm CTXH");
        }

        FirebaseFirestore.getInstance().collection(Constants.COL_COMPLAINTS).add(c)
                .addOnSuccessListener(ref -> {
                    setSubmitting(false);
                    toast("Đã gửi khiếu nại.");
                    edtReason.setText("");
                    clearAttachment();
                    bindTargetDropdown();
                })
                .addOnFailureListener(e -> {
                    setSubmitting(false);
                    toast("Lỗi gửi khiếu nại: " + e.getMessage());
                });
    }

    // Xóa ảnh đính kèm
    private void clearAttachment() {
        attachUri = null;
        imgAttach.setVisibility(View.GONE);
        btnAttach.setVisibility(View.VISIBLE);
        btnRemoveAttach.setVisibility(View.GONE);
    }

    // Trạng thái gửi đơn
    private void setSubmitting(boolean submitting) {
        progressBar.setVisibility(submitting ? View.VISIBLE : View.INVISIBLE);
        btnSubmitComplaint.setEnabled(!submitting);
    }

    // Hiển thị Toast
    private void toast(String m) {
        Toast.makeText(this, m, Toast.LENGTH_LONG).show();
    }

    // Hủy listener khi Activity bị hủy
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (complaintListener != null) complaintListener.remove();
    }
}
