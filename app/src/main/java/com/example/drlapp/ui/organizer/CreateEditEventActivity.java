package com.example.drlapp.ui.organizer;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.drlapp.R;
import com.example.drlapp.models.Criterion;
import com.example.drlapp.models.Event;
import com.example.drlapp.models.Semester;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.DateTimeUtils;
import com.example.drlapp.utils.EventHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// Màn hình tạo mới và chỉnh sửa thông tin sự kiện
public class CreateEditEventActivity extends AppCompatActivity {

    // Khai báo Hằng số Intent Extra
    public static final String EXTRA_EVENT_ID = "extra_event_id";

    // Khai báo các View giao diện
    private Spinner spinnerSemester, spinnerCriterion;
    private TextInputEditText edtTitle, edtDescription, edtLocation, edtMaxParticipants, edtPoints;
    private MaterialButton btnRegStartTime, btnRegEndTime, btnStartTime, btnEndTime, btnSaveEvent;
    private RadioGroup rgPointType;
    private LinearLayout layoutCriterion;

    // Khai báo danh sách và Spinner Adapter
    private final List<Semester> semesterList = new ArrayList<>();
    private final List<Criterion> criterionList = new ArrayList<>();
    private final List<String> criterionLabels = new ArrayList<>();
    private ArrayAdapter<Semester> semesterAdapter;
    private ArrayAdapter<String> criterionAdapter;

    // Khai báo kết nối Firestore và biến sự kiện
    private FirebaseFirestore db;
    private String editEventId;
    private Event existingEvent;
    private long regStartTimeMillis = 0;
    private long regEndTimeMillis = 0;
    private long startTimeMillis = 0;
    private long endTimeMillis = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_edit_event);

        // Khởi tạo Firebase và lấy Event ID (nếu sửa sự kiện)
        db = FirebaseFirestore.getInstance();
        editEventId = getIntent().getStringExtra(EXTRA_EVENT_ID);

        // Cấu hình Toolbar
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(editEventId == null ? "Tạo sự kiện mới" : "Cập nhật sự kiện");
        toolbar.setNavigationOnClickListener(v -> finish());

        // Ánh xạ View giao diện
        spinnerSemester = findViewById(R.id.spinnerSemester);
        spinnerCriterion = findViewById(R.id.spinnerCriterion);
        edtTitle = findViewById(R.id.edtTitle);
        edtDescription = findViewById(R.id.edtDescription);
        edtLocation = findViewById(R.id.edtLocation);
        edtMaxParticipants = findViewById(R.id.edtMaxParticipants);
        edtPoints = findViewById(R.id.edtPoints);
        btnRegStartTime = findViewById(R.id.btnRegStartTime);
        btnRegEndTime = findViewById(R.id.btnRegEndTime);
        btnStartTime = findViewById(R.id.btnStartTime);
        btnEndTime = findViewById(R.id.btnEndTime);
        btnSaveEvent = findViewById(R.id.btnSaveEvent);
        rgPointType = findViewById(R.id.rgPointType);
        layoutCriterion = findViewById(R.id.layoutCriterion);

        // Cấu hình Adapter cho Spinner Học kỳ và Tiêu chí
        semesterAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, semesterList);
        spinnerSemester.setAdapter(semesterAdapter);

        criterionAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, criterionLabels);
        spinnerCriterion.setAdapter(criterionAdapter);

        // Lắng nghe sự kiện chọn học kỳ để tải danh sách tiêu chí tương ứng
        spinnerSemester.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                loadCriteria(semesterList.get(position).getId());
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Toggle ẩn/hiện chọn tiêu chí ĐRL khi chọn RadioButton ĐRL/CTXH
        rgPointType.setOnCheckedChangeListener((group, checkedId) ->
                layoutCriterion.setVisibility(checkedId == R.id.rbDrl ? View.VISIBLE : View.GONE));

        // Sự kiện chọn các mốc thời gian đăng ký và diễn ra
        btnRegStartTime.setOnClickListener(v -> DateTimeUtils.pickDateTime(this, regStartTimeMillis, millis -> {
            regStartTimeMillis = millis;
            btnRegStartTime.setText("Mở ĐK: " + DateTimeUtils.formatDateTime(millis));
        }));

        btnRegEndTime.setOnClickListener(v -> DateTimeUtils.pickDateTime(this, regEndTimeMillis, millis -> {
            regEndTimeMillis = millis;
            btnRegEndTime.setText("Đóng ĐK: " + DateTimeUtils.formatDateTime(millis));
        }));

        btnStartTime.setOnClickListener(v -> DateTimeUtils.pickDateTime(this, startTimeMillis, millis -> {
            startTimeMillis = millis;
            btnStartTime.setText("Bắt đầu: " + DateTimeUtils.formatDateTime(millis));
        }));

        btnEndTime.setOnClickListener(v -> DateTimeUtils.pickDateTime(this, endTimeMillis, millis -> {
            endTimeMillis = millis;
            btnEndTime.setText("Kết thúc: " + DateTimeUtils.formatDateTime(millis));
        }));

        // Sự kiện lưu sự kiện
        btnSaveEvent.setOnClickListener(v -> saveEvent());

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
            semesterAdapter.notifyDataSetChanged();
            if (!semesterList.isEmpty()) {
                spinnerSemester.setSelection(activeIdx);
            }
            if (editEventId != null) loadExistingEvent();
        });
    }

    // Tải danh sách tiêu chí ĐRL theo học kỳ chọn
    private void loadCriteria(String semesterId) {
        db.collection(Constants.COL_CRITERIA)
                .whereEqualTo("semesterId", semesterId)
                .get()
                .addOnSuccessListener(query -> {
                    criterionList.clear();
                    criterionLabels.clear();
                    for (DocumentSnapshot doc : query.getDocuments()) {
                        Criterion c = doc.toObject(Criterion.class);
                        if (c != null) {
                            c.setId(doc.getId());
                            criterionList.add(c);
                        }
                    }
                    criterionList.sort((a, b) -> a.getCode().compareToIgnoreCase(b.getCode()));
                    for (Criterion c : criterionList) {
                        criterionLabels.add(c.getCode() + " - " + c.getName() + " (Tối đa " + c.getMaxScore() + "đ)");
                    }
                    criterionAdapter.notifyDataSetChanged();

                    if (existingEvent != null && existingEvent.getCriterionId() != null) {
                        for (int i = 0; i < criterionList.size(); i++) {
                            if (criterionList.get(i).getId().equals(existingEvent.getCriterionId())) {
                                spinnerCriterion.setSelection(i);
                                break;
                            }
                        }
                    }
                });
    }

    // Tải thông tin sự kiện cũ nếu đang ở chế độ chỉnh sửa
    private void loadExistingEvent() {
        db.collection(Constants.COL_EVENTS).document(editEventId).get().addOnSuccessListener(doc -> {
            existingEvent = doc.toObject(Event.class);
            if (existingEvent == null) return;
            existingEvent.setId(doc.getId());

            edtTitle.setText(existingEvent.getTitle());
            edtDescription.setText(existingEvent.getDescription());
            edtLocation.setText(existingEvent.getLocation());
            edtMaxParticipants.setText(String.valueOf(existingEvent.getMaxParticipants()));
            edtPoints.setText(String.valueOf(existingEvent.getPoints()));

            regStartTimeMillis = existingEvent.getRegistrationStartTime();
            regEndTimeMillis = existingEvent.getRegistrationEndTime();
            if (regStartTimeMillis > 0) {
                btnRegStartTime.setText("Mở ĐK: " + DateTimeUtils.formatDateTime(regStartTimeMillis));
            }
            if (regEndTimeMillis > 0) {
                btnRegEndTime.setText("Đóng ĐK: " + DateTimeUtils.formatDateTime(regEndTimeMillis));
            }

            startTimeMillis = existingEvent.getStartTime();
            endTimeMillis = existingEvent.getEndTime();
            if (startTimeMillis > 0) {
                btnStartTime.setText("Bắt đầu: " + DateTimeUtils.formatDateTime(startTimeMillis));
            }
            if (endTimeMillis > 0) {
                btnEndTime.setText("Kết thúc: " + DateTimeUtils.formatDateTime(endTimeMillis));
            }

            rgPointType.check(Constants.POINT_TYPE_CTXH.equals(existingEvent.getPointType())
                    ? R.id.rbCtxh : R.id.rbDrl);

            for (int i = 0; i < semesterList.size(); i++) {
                if (semesterList.get(i).getId().equals(existingEvent.getSemesterId())) {
                    spinnerSemester.setSelection(i);
                    break;
                }
            }
        });
    }

    // Kiểm tra dữ liệu và lưu sự kiện lên Firestore
    private void saveEvent() {
        if (semesterList.isEmpty()) {
            Toast.makeText(this, "Hệ thống chưa có học kỳ nào", Toast.LENGTH_SHORT).show();
            return;
        }

        String title = getText(edtTitle);
        String desc = getText(edtDescription);
        String location = getText(edtLocation);
        String maxStr = getText(edtMaxParticipants);
        String pointsStr = getText(edtPoints);
        boolean isDrl = rgPointType.getCheckedRadioButtonId() == R.id.rbDrl;

        if (TextUtils.isEmpty(title) || TextUtils.isEmpty(location)
                || TextUtils.isEmpty(maxStr) || TextUtils.isEmpty(pointsStr)) {
            Toast.makeText(this, "Vui lòng nhập đầy đủ các trường bắt buộc (*)", Toast.LENGTH_SHORT).show();
            return;
        }

        String timeError = EventHelper.validateEventTimes(
                regStartTimeMillis, regEndTimeMillis, startTimeMillis, endTimeMillis);
        if (timeError != null) {
            Toast.makeText(this, timeError, Toast.LENGTH_SHORT).show();
            return;
        }

        if (isDrl && criterionList.isEmpty()) {
            Toast.makeText(this, "Học kỳ này chưa có tiêu chí ĐRL", Toast.LENGTH_SHORT).show();
            return;
        }

        int maxParticipants = Integer.parseInt(maxStr);
        int points = Integer.parseInt(pointsStr);
        if (maxParticipants <= 0 || points <= 0) {
            Toast.makeText(this, "Số lượng và điểm cộng phải lớn hơn 0", Toast.LENGTH_SHORT).show();
            return;
        }

        btnSaveEvent.setEnabled(false);
        DocumentReference ref = editEventId == null
                ? db.collection(Constants.COL_EVENTS).document()
                : db.collection(Constants.COL_EVENTS).document(editEventId);

        Event event = existingEvent != null ? existingEvent : new Event();
        event.setId(ref.getId());
        event.setSemesterId(semesterList.get(spinnerSemester.getSelectedItemPosition()).getId());
        event.setOrganizerUid(FirebaseAuth.getInstance().getUid());
        event.setTitle(title);
        event.setDescription(desc);
        event.setLocation(location);
        event.setRegistrationStartTime(regStartTimeMillis);
        event.setRegistrationEndTime(regEndTimeMillis);
        event.setStartTime(startTimeMillis);
        event.setEndTime(endTimeMillis);
        event.setMaxParticipants(maxParticipants);
        event.setPoints(points);

        if (isDrl) {
            Criterion selectedCriterion = criterionList.get(spinnerCriterion.getSelectedItemPosition());
            event.setPointType(Constants.POINT_TYPE_DRL);
            event.setCriterionId(selectedCriterion.getId());
            event.setCriterionName(selectedCriterion.getCode());
        } else {
            event.setPointType(Constants.POINT_TYPE_CTXH);
            event.setCriterionId(null);
            event.setCriterionName(null);
        }

        if (editEventId == null) {
            event.setQrSecret(UUID.randomUUID().toString());
            event.setCreatedAt(System.currentTimeMillis());
        }

        ref.set(event)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "Đã lưu sự kiện", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    btnSaveEvent.setEnabled(true);
                    Toast.makeText(this, "Lỗi lưu sự kiện: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // Hàm phụ trợ lấy chuỗi text từ TextInputEditText
    private String getText(TextInputEditText edt) {
        return edt.getText() != null ? edt.getText().toString().trim() : "";
    }
}
