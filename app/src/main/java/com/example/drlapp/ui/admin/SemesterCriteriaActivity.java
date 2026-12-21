package com.example.drlapp.ui.admin;

import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.models.Criterion;
import com.example.drlapp.models.Semester;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.DialogHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// Màn hình quản lý Học kỳ và Khung tiêu chí ĐRL
public class SemesterCriteriaActivity extends AppCompatActivity {

    // Khai báo View giao diện
    private Spinner spinnerSemesters;
    private TextView tvTotalScore;
    private CriterionAdapter adapter;

    // Khai báo danh sách và Adapter Spinner
    private final List<Semester> semesterList = new ArrayList<>();
    private final List<Criterion> criterionList = new ArrayList<>();
    private ArrayAdapter<Semester> spinnerAdapter;
    private Semester selectedSemester;

    // Khai báo kết nối Firestore
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_semester_criteria);

        // Khởi tạo Firebase
        db = FirebaseFirestore.getInstance();

        // Cấu hình Toolbar
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        // Ánh xạ View giao diện
        spinnerSemesters = findViewById(R.id.spinnerSemesters);
        tvTotalScore = findViewById(R.id.tvTotalScore);

        // Cấu hình Spinner Học kỳ
        spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, semesterList);
        spinnerSemesters.setAdapter(spinnerAdapter);
        spinnerSemesters.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedSemester = semesterList.get(position);
                loadCriteria(selectedSemester.getId());
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Cấu hình RecyclerView Tiêu chí
        RecyclerView rvCriteria = findViewById(R.id.rvCriteria);
        rvCriteria.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CriterionAdapter(criterionList, new CriterionAdapter.OnCriterionActionListener() {
            @Override
            public void onEdit(Criterion criterion) {
                showCriterionDialog(criterion);
            }

            @Override
            public void onDelete(Criterion criterion) {
                new MaterialAlertDialogBuilder(SemesterCriteriaActivity.this)
                        .setTitle("Xóa tiêu chí")
                        .setMessage("Bạn muốn xóa tiêu chí " + criterion.getCode() + "?")
                        .setPositiveButton("Xóa", (d, w) -> deleteCriterion(criterion))
                        .setNegativeButton("Hủy", null)
                        .show();
            }
        });
        rvCriteria.setAdapter(adapter);

        // Sự kiện các nút bấm
        findViewById(R.id.btnCreateSemester).setOnClickListener(v -> showCreateSemesterDialog());
        findViewById(R.id.btnSetActiveSemester).setOnClickListener(v -> setActiveSemester());
        findViewById(R.id.btnAddCriterion).setOnClickListener(v -> showCriterionDialog(null));
        findViewById(R.id.btnSeedDefaultCriteria).setOnClickListener(v -> seedDefaultCriteria());

        // Tải danh sách học kỳ
        loadSemesters();
    }

    // Tải danh sách học kỳ từ Firestore
    private void loadSemesters() {
        db.collection(Constants.COL_SEMESTERS).get().addOnSuccessListener(query -> {
            semesterList.clear();
            int activeIdx = 0;
            for (DocumentSnapshot doc : query.getDocuments()) {
                Semester s = doc.toObject(Semester.class);
                if (s != null) {
                    s.setId(doc.getId());
                    semesterList.add(s);
                    if (s.isActive()) activeIdx = semesterList.size() - 1;
                }
            }
            spinnerAdapter.notifyDataSetChanged();
            if (!semesterList.isEmpty()) {
                spinnerSemesters.setSelection(activeIdx);
                selectedSemester = semesterList.get(activeIdx);
                loadCriteria(selectedSemester.getId());
            } else {
                selectedSemester = null;
                criterionList.clear();
                adapter.notifyDataSetChanged();
                tvTotalScore.setText("Khung tiêu chí (Chưa có học kỳ)");
            }
        });
    }

    // Hiển thị hộp thoại tạo học kỳ mới
    private void showCreateSemesterDialog() {
        DialogHelper.showInputDialog(
                this,
                "Tạo học kỳ mới",
                "Nhập tên học kỳ (VD: Học kỳ 1 (2025 - 2026))",
                "Tên học kỳ",
                null,
                InputType.TYPE_CLASS_TEXT,
                name -> {
                    if (TextUtils.isEmpty(name)) return;
                    DocumentReference ref = db.collection(Constants.COL_SEMESTERS).document();
                    boolean isFirst = semesterList.isEmpty();
                    Semester semester = new Semester(ref.getId(), name, "", isFirst);
                    ref.set(semester).addOnSuccessListener(unused -> {
                        Toast.makeText(this, "Đã tạo học kỳ", Toast.LENGTH_SHORT).show();
                        loadSemesters();
                    });
                }
        );
    }

    // Đặt học kỳ đang chọn làm học kỳ hiện tại
    private void setActiveSemester() {
        if (selectedSemester == null) {
            Toast.makeText(this, "Vui lòng tạo học kỳ trước", Toast.LENGTH_SHORT).show();
            return;
        }
        WriteBatch batch = db.batch();
        for (Semester s : semesterList) {
            DocumentReference ref = db.collection(Constants.COL_SEMESTERS).document(s.getId());
            batch.update(ref, "active", s.getId().equals(selectedSemester.getId()));
        }
        batch.commit().addOnSuccessListener(unused -> {
            Toast.makeText(this, "Đã kích hoạt: " + selectedSemester.getName(), Toast.LENGTH_SHORT).show();
            loadSemesters();
        });
    }

    // Tải danh sách tiêu chí rèn luyện của học kỳ
    private void loadCriteria(String semesterId) {
        db.collection(Constants.COL_CRITERIA)
                .whereEqualTo("semesterId", semesterId)
                .get()
                .addOnSuccessListener(query -> {
                    criterionList.clear();
                    int total = 0;
                    for (DocumentSnapshot doc : query.getDocuments()) {
                        Criterion c = doc.toObject(Criterion.class);
                        if (c != null) {
                            c.setId(doc.getId());
                            criterionList.add(c);
                            total += c.getMaxScore();
                        }
                    }
                    criterionList.sort((a, b) -> a.getCode().compareToIgnoreCase(b.getCode()));
                    adapter.notifyDataSetChanged();
                    tvTotalScore.setText("Khung tiêu chí (Tổng: " + total + "/100đ)");
                });
    }

    // Hiển thị hộp thoại thêm/sửa tiêu chí
    private void showCriterionDialog(Criterion existing) {
        if (selectedSemester == null) {
            Toast.makeText(this, "Vui lòng tạo học kỳ trước", Toast.LENGTH_SHORT).show();
            return;
        }
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_criterion, null);
        TextInputEditText edtCode = view.findViewById(R.id.edtCriterionCode);
        TextInputEditText edtName = view.findViewById(R.id.edtCriterionName);
        TextInputEditText edtMax = view.findViewById(R.id.edtCriterionMaxScore);
        TextInputEditText edtDesc = view.findViewById(R.id.edtCriterionDesc);

        if (existing != null) {
            edtCode.setText(existing.getCode());
            edtName.setText(existing.getName());
            edtMax.setText(String.valueOf(existing.getMaxScore()));
            edtDesc.setText(existing.getDescription());
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(existing == null ? "Thêm tiêu chí ĐRL" : "Sửa tiêu chí ĐRL")
                .setView(view)
                .setPositiveButton("Lưu", (dialog, which) -> {
                    String code = edtCode.getText() != null ? edtCode.getText().toString().trim() : "";
                    String name = edtName.getText() != null ? edtName.getText().toString().trim() : "";
                    String maxStr = edtMax.getText() != null ? edtMax.getText().toString().trim() : "";
                    String desc = edtDesc.getText() != null ? edtDesc.getText().toString().trim() : "";

                    if (code.isEmpty() || name.isEmpty() || maxStr.isEmpty()) {
                        Toast.makeText(this, "Vui lòng nhập đủ Mã, Tên và Điểm tối đa", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    int maxScore = Integer.parseInt(maxStr);
                    DocumentReference ref = existing == null
                            ? db.collection(Constants.COL_CRITERIA).document()
                            : db.collection(Constants.COL_CRITERIA).document(existing.getId());

                    Criterion criterion = new Criterion(ref.getId(), selectedSemester.getId(), code, name, maxScore, desc);
                    ref.set(criterion).addOnSuccessListener(unused -> {
                        Toast.makeText(this, "Đã lưu tiêu chí", Toast.LENGTH_SHORT).show();
                        loadCriteria(selectedSemester.getId());
                    });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    // Xóa tiêu chí
    private void deleteCriterion(Criterion criterion) {
        db.collection(Constants.COL_CRITERIA).document(criterion.getId())
                .delete()
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "Đã xóa tiêu chí", Toast.LENGTH_SHORT).show();
                    loadCriteria(selectedSemester.getId());
                });
    }

    // Nạp bộ 5 tiêu chí chuẩn 100 điểm
    private void seedDefaultCriteria() {
        if (selectedSemester == null) {
            Toast.makeText(this, "Vui lòng tạo học kỳ trước", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!criterionList.isEmpty()) {
            Toast.makeText(this, "Học kỳ này đã có tiêu chí rồi", Toast.LENGTH_SHORT).show();
            return;
        }
        String semId = selectedSemester.getId();
        List<Criterion> defaults = Arrays.asList(
                new Criterion("", semId, "TC1", "Ý thức tham gia học tập", 20, "Tham gia CLB học thuật, hội thảo khoa học, NCKH"),
                new Criterion("", semId, "TC2", "Ý thức chấp hành nội quy, quy chế", 25, "Chấp hành nội quy nhà trường, quy chế thi"),
                new Criterion("", semId, "TC3", "Hoạt động chính trị, xã hội, văn hóa, thể thao", 20, "Tham gia các hoạt động Đoàn - Hội, tình nguyện"),
                new Criterion("", semId, "TC4", "Ý thức công dân trong quan hệ cộng đồng", 25, "Chấp hành pháp luật, hoạt động công tác xã hội"),
                new Criterion("", semId, "TC5", "Ý thức tham gia công tác cán bộ lớp, đoàn thể", 10, "Ban cán sự lớp, BCH Đoàn - Hội, thành tích đặc biệt")
        );

        WriteBatch batch = db.batch();
        for (Criterion c : defaults) {
            DocumentReference ref = db.collection(Constants.COL_CRITERIA).document();
            c.setId(ref.getId());
            batch.set(ref, c);
        }
        batch.commit().addOnSuccessListener(unused -> {
            Toast.makeText(this, "Đã nạp bộ 5 tiêu chí chuẩn (100đ)", Toast.LENGTH_SHORT).show();
            loadCriteria(semId);
        });
    }
}
