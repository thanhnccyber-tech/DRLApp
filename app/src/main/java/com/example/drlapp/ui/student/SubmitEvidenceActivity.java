package com.example.drlapp.ui.student;

import android.Manifest;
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
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.drlapp.R;
import com.example.drlapp.models.Criterion;
import com.example.drlapp.models.Evidence;
import com.example.drlapp.models.Semester;
import com.example.drlapp.models.User;
import com.example.drlapp.utils.CloudinaryHelper;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.DateTimeUtils;
import com.example.drlapp.utils.SemesterHelper;
import com.example.drlapp.utils.UiHelper;
import com.example.drlapp.utils.UserSession;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

// Màn hình nộp minh chứng hoạt động ngoài trường cho Sinh viên
public class SubmitEvidenceActivity extends AppCompatActivity {

    // Khai báo View giao diện
    private MaterialAutoCompleteTextView dropSemester, dropCriterion;
    private TextInputLayout tilTitle, tilDate;
    private TextInputEditText edtTitle, edtDescription, edtDate;
    private ImageView imgPreview;
    private TextView tvImagePlaceholder, tvEmptyEvidence;
    private MaterialButton btnSubmit, btnCamera, btnGallery;
    private ProgressBar progressBar;

    // Khai báo danh sách dữ liệu và Adapter lịch sử minh chứng
    private final List<Semester> semesters = new ArrayList<>();
    private final List<Criterion> criteria = new ArrayList<>();
    private final List<Evidence> history = new ArrayList<>();
    private EvidenceAdapter historyAdapter;

    // Khai báo biến
    private Semester selectedSemester;
    private int selectedCriterionIndex = -1;
    private long activityTime = 0;
    private Uri imageUri;
    private Uri cameraOutputUri;
    private User user;
    private ListenerRegistration historyListener;

    // Launchers chọn ảnh từ thư viện
    private final ActivityResultLauncher<String> pickImage =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) setImage(uri);
            });

    // Launchers chụp ảnh từ Camera
    private final ActivityResultLauncher<Uri> takePicture =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), ok -> {
                if (ok && cameraOutputUri != null) setImage(cameraOutputUri);
            });

    // Launcher quyền Camera
    private final ActivityResultLauncher<String> cameraPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) launchCamera();
                else Toast.makeText(this, "Cần cấp quyền camera để chụp ảnh. Bạn vẫn có thể chọn ảnh từ thư viện.",
                        Toast.LENGTH_LONG).show();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_submit_evidence);

        // Cấu hình Toolbar
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        // Ánh xạ View giao diện
        dropSemester = findViewById(R.id.dropSemester);
        dropCriterion = findViewById(R.id.dropCriterion);
        tilTitle = findViewById(R.id.tilTitle);
        tilDate = findViewById(R.id.tilDate);
        edtTitle = findViewById(R.id.edtTitle);
        edtDescription = findViewById(R.id.edtDescription);
        edtDate = findViewById(R.id.edtDate);
        imgPreview = findViewById(R.id.imgPreview);
        tvImagePlaceholder = findViewById(R.id.tvImagePlaceholder);
        tvEmptyEvidence = findViewById(R.id.tvEmptyEvidence);
        btnSubmit = findViewById(R.id.btnSubmit);
        btnCamera = findViewById(R.id.btnCamera);
        btnGallery = findViewById(R.id.btnGallery);
        progressBar = findViewById(R.id.progressBar);

        // Cấu hình RecyclerView lịch sử minh chứng đã nộp
        RecyclerView rv = findViewById(R.id.rvEvidences);
        rv.setLayoutManager(new LinearLayoutManager(this));
        historyAdapter = new EvidenceAdapter(history);
        rv.setAdapter(historyAdapter);

        // Sự kiện các nút bấm
        edtDate.setOnClickListener(v -> DateTimeUtils.pickDateTime(this, activityTime, millis -> {
            activityTime = millis;
            edtDate.setText(DateTimeUtils.formatDateTime(millis));
            tilDate.setError(null);
        }));
        btnGallery.setOnClickListener(v -> pickImage.launch("image/*"));
        btnCamera.setOnClickListener(v -> cameraPermission.launch(Manifest.permission.CAMERA));
        btnSubmit.setOnClickListener(v -> submit());

        // Tải thông tin người dùng
        UserSession.load(new UserSession.Callback() {
            @Override
            public void onLoaded(User u) {
                user = u;
                listenHistory();
                loadSemesters();
            }

            @Override
            public void onError(String message) {
                Toast.makeText(SubmitEvidenceActivity.this, message, Toast.LENGTH_LONG).show();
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
                selectedSemester = SemesterHelper.pickDefault(list);
                List<String> labels = new ArrayList<>();
                for (Semester s : list) labels.add(s.toString());
                UiHelper.bindDropdown(dropSemester, labels, list.indexOf(selectedSemester), pos -> {
                    selectedSemester = semesters.get(pos);
                    loadCriteria();
                });
                loadCriteria();
            }

            @Override
            public void onError(String message) {
                Toast.makeText(SubmitEvidenceActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    // Tải danh sách tiêu chí rèn luyện
    private void loadCriteria() {
        criteria.clear();
        selectedCriterionIndex = -1;
        if (selectedSemester == null) {
            bindCriterionDropdown();
            return;
        }
        FirebaseFirestore.getInstance().collection(Constants.COL_CRITERIA)
                .whereEqualTo("semesterId", selectedSemester.getId())
                .get()
                .addOnSuccessListener(query -> {
                    for (DocumentSnapshot doc : query.getDocuments()) {
                        Criterion c = doc.toObject(Criterion.class);
                        if (c != null) {
                            c.setId(doc.getId());
                            criteria.add(c);
                        }
                    }
                    criteria.sort((a, b) -> String.valueOf(a.getCode()).compareToIgnoreCase(String.valueOf(b.getCode())));
                    bindCriterionDropdown();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Lỗi tải tiêu chí: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    bindCriterionDropdown();
                });
    }

    // Bơm tiêu chí vào Dropdown
    private void bindCriterionDropdown() {
        List<String> labels = new ArrayList<>();
        for (Criterion c : criteria) {
            labels.add(c.getCode() + " - " + c.getName() + " (tối đa " + c.getMaxScore() + "đ)");
        }
        labels.add("CTXH - Công tác xã hội");
        UiHelper.bindDropdown(dropCriterion, labels, -1, pos -> selectedCriterionIndex = pos);
    }

    // Lắng nghe lịch sử các minh chứng đã nộp của sinh viên
    private void listenHistory() {
        historyListener = FirebaseFirestore.getInstance().collection(Constants.COL_EVIDENCES)
                .whereEqualTo("studentUid", user.getUid())
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null || snapshots == null) return;
                    history.clear();
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        Evidence ev = doc.toObject(Evidence.class);
                        if (ev != null) {
                            ev.setId(doc.getId());
                            history.add(ev);
                        }
                    }
                    history.sort((a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
                    historyAdapter.notifyDataSetChanged();
                    tvEmptyEvidence.setVisibility(history.isEmpty() ? View.VISIBLE : View.GONE);
                });
    }

    // Chụp và chọn ảnh minh chứng

    // Khởi chạy ứng dụng Camera
    private void launchCamera() {
        try {
            File dir = new File(getCacheDir(), "evidence");
            if (!dir.exists() && !dir.mkdirs()) {
                Toast.makeText(this, "Không tạo được thư mục lưu ảnh.", Toast.LENGTH_SHORT).show();
                return;
            }
            File file = File.createTempFile("evidence_", ".jpg", dir);
            cameraOutputUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);
            takePicture.launch(cameraOutputUri);
        } catch (Exception e) {
            Toast.makeText(this, "Không mở được camera: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    // Gán ảnh chọn được lên ImageView
    private void setImage(Uri uri) {
        imageUri = uri;
        imgPreview.setVisibility(View.VISIBLE);
        tvImagePlaceholder.setVisibility(View.GONE);
        Glide.with(this).load(uri).into(imgPreview);
    }

    // Gửi minh chứng

    // Kiểm tra và thực hiện tải ảnh lên Cloudinary
    private void submit() {
        tilTitle.setError(null);
        tilDate.setError(null);

        String title = edtTitle.getText() != null ? edtTitle.getText().toString().trim() : "";
        String desc = edtDescription.getText() != null ? edtDescription.getText().toString().trim() : "";

        if (user == null || selectedSemester == null) {
            toast("Chưa tải xong học kỳ, vui lòng thử lại.");
            return;
        }
        if (selectedCriterionIndex < 0) {
            toast("Vui lòng chọn tiêu chí điểm.");
            return;
        }
        if (TextUtils.isEmpty(title)) {
            tilTitle.setError("Vui lòng nhập tên hoạt động");
            return;
        }
        if (activityTime <= 0) {
            tilDate.setError("Vui lòng chọn thời gian tham gia");
            return;
        }
        if (activityTime > System.currentTimeMillis()) {
            tilDate.setError("Thời gian tham gia không được ở tương lai");
            return;
        }
        if (imageUri == null) {
            toast("Vui lòng chụp hoặc chọn ảnh minh chứng.");
            return;
        }

        setSubmitting(true);
        CloudinaryHelper.uploadImage(this, imageUri, new CloudinaryHelper.UploadCallback() {
            @Override
            public void onSuccess(String imageUrl) {
                saveEvidence(title, desc, imageUrl);
            }

            @Override
            public void onError(String message) {
                setSubmitting(false);
                toast(message);
            }
        });
    }

    // Lưu minh chứng lên Firestore ở trạng thái PENDING
    private void saveEvidence(String title, String desc, String imageUrl) {
        Evidence ev = new Evidence();
        ev.setStudentUid(user.getUid());
        ev.setStudentId(user.getStudentId());
        ev.setFullName(user.getFullName());
        ev.setClassName(user.getClassName());
        ev.setFaculty(user.getFaculty());
        ev.setSemesterId(selectedSemester.getId());
        ev.setTitle(title);
        ev.setDescription(desc);
        ev.setActivityTime(activityTime);
        ev.setImageUrl(imageUrl);
        ev.setStatus(Constants.EVIDENCE_STATUS_PENDING);
        ev.setPoints(0);
        ev.setCreatedAt(System.currentTimeMillis());

        if (selectedCriterionIndex < criteria.size()) {
            Criterion c = criteria.get(selectedCriterionIndex);
            ev.setPointType(Constants.POINT_TYPE_DRL);
            ev.setCriterionId(c.getId());
            ev.setCriterionName(c.getCode());
        } else {
            ev.setPointType(Constants.POINT_TYPE_CTXH);
        }

        FirebaseFirestore.getInstance().collection(Constants.COL_EVIDENCES).add(ev)
                .addOnSuccessListener(ref -> {
                    setSubmitting(false);
                    toast("Đã gửi minh chứng, vui lòng chờ duyệt.");
                    resetForm();
                })
                .addOnFailureListener(e -> {
                    setSubmitting(false);
                    toast("Lỗi lưu minh chứng: " + e.getMessage());
                });
    }

    // Reset lại Form nhập dữ liệu
    private void resetForm() {
        edtTitle.setText("");
        edtDescription.setText("");
        edtDate.setText("");
        activityTime = 0;
        imageUri = null;
        imgPreview.setVisibility(View.GONE);
        tvImagePlaceholder.setVisibility(View.VISIBLE);
    }

    // Trạng thái gửi
    private void setSubmitting(boolean submitting) {
        progressBar.setVisibility(submitting ? View.VISIBLE : View.INVISIBLE);
        btnSubmit.setEnabled(!submitting);
        btnCamera.setEnabled(!submitting);
        btnGallery.setEnabled(!submitting);
    }

    // Hiển thị Toast
    private void toast(String m) {
        Toast.makeText(this, m, Toast.LENGTH_LONG).show();
    }

    // Hủy listener khi Activity bị hủy
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (historyListener != null) historyListener.remove();
    }
}
