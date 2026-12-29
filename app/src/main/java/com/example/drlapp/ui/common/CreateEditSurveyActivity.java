package com.example.drlapp.ui.common;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.drlapp.R;
import com.example.drlapp.models.AppNotification;
import com.example.drlapp.models.Criterion;
import com.example.drlapp.models.Question;
import com.example.drlapp.models.Semester;
import com.example.drlapp.models.Survey;
import com.example.drlapp.models.User;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.DateTimeUtils;
import com.example.drlapp.utils.DialogHelper;
import com.example.drlapp.utils.SemesterHelper;
import com.example.drlapp.utils.UserSession;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// Activity tạo bài khảo sát mới dành cho Admin và Ban tổ chức
public class CreateEditSurveyActivity extends AppCompatActivity {

    // Khai báo View giao diện
    private Spinner spinnerSemester, spinnerCriterion;
    private TextInputLayout tilStartTime, tilEndTime;
    private TextInputEditText etTitle, etDescription, etPoints, etStartTime, etEndTime;
    private LinearLayout layoutQuestionsContainer;
    private TextView tvNoQuestions;
    private Button btnSaveSurvey;

    // Khai báo kết nối Firebase và dữ liệu người dùng
    private FirebaseFirestore db;
    private User currentUser;

    // Khai báo mốc thời gian mặc định (bắt đầu từ hiện tại, hạn sau 7 ngày)
    private long startTimeMillis = System.currentTimeMillis();
    private long endTimeMillis = System.currentTimeMillis() + (7L * 24L * 3600L * 1000L);

    // Khai báo danh sách học kỳ, tiêu chí và câu hỏi
    private final List<Semester> semesters = new ArrayList<>();
    private final List<Criterion> criteria = new ArrayList<>();
    private final List<Question> questionList = new ArrayList<>();
    private String loadedSemesterId = null;
    private int criteriaRequestToken = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_survey);

        // Khởi tạo Firebase
        db = FirebaseFirestore.getInstance();

        // Cấu hình Toolbar
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        // Ánh xạ View giao diện
        spinnerSemester = findViewById(R.id.spinnerSemester);
        spinnerCriterion = findViewById(R.id.spinnerCriterion);
        tilStartTime = findViewById(R.id.tilStartTime);
        tilEndTime = findViewById(R.id.tilEndTime);
        etTitle = findViewById(R.id.etTitle);
        etDescription = findViewById(R.id.etDescription);
        etPoints = findViewById(R.id.etPoints);
        etStartTime = findViewById(R.id.etStartTime);
        etEndTime = findViewById(R.id.etEndTime);
        layoutQuestionsContainer = findViewById(R.id.layoutQuestionsContainer);
        tvNoQuestions = findViewById(R.id.tvNoQuestions);
        btnSaveSurvey = findViewById(R.id.btnSaveSurvey);

        btnSaveSurvey.setEnabled(false);
        updateDateTimeFields();

        // Sự kiện chọn ngày giờ bắt đầu và kết thúc
        View.OnClickListener pickStart = v -> DateTimeUtils.pickDateTime(this, startTimeMillis, selected -> {
            startTimeMillis = selected;
            updateDateTimeFields();
        });
        View.OnClickListener pickEnd = v -> DateTimeUtils.pickDateTime(this, endTimeMillis, selected -> {
            endTimeMillis = selected;
            updateDateTimeFields();
        });
        etStartTime.setOnClickListener(pickStart);
        tilStartTime.setEndIconOnClickListener(pickStart);
        etEndTime.setOnClickListener(pickEnd);
        tilEndTime.setEndIconOnClickListener(pickEnd);

        // Lắng nghe đổi học kỳ để tải lại đúng bộ tiêu chí
        spinnerSemester.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < semesters.size()) {
                    loadCriteria(semesters.get(position).getId());
                }
            }

            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Sự kiện thêm câu hỏi và lưu khảo sát
        findViewById(R.id.btnAddQuestion).setOnClickListener(v -> showQuestionDialog(-1));
        btnSaveSurvey.setOnClickListener(v -> saveSurvey());

        // Tải thông tin người dùng hiện tại
        UserSession.load(new UserSession.Callback() {
            @Override
            public void onLoaded(User user) {
                currentUser = user;
                btnSaveSurvey.setEnabled(true);
                if (Constants.ROLE_ADMIN.equals(user.getRole())) {
                    btnSaveSurvey.setText("Phát hành khảo sát (Duyệt ngay)");
                } else {
                    btnSaveSurvey.setText("Gửi đề xuất khảo sát");
                }
                loadSemesters();
            }

            @Override
            public void onError(String message) {
                toast(message);
            }
        });
    }

    // Cập nhật chuỗi hiển thị thời gian bắt đầu và kết thúc
    private void updateDateTimeFields() {
        etStartTime.setText(DateTimeUtils.formatDateTime(startTimeMillis));
        etEndTime.setText(DateTimeUtils.formatDateTime(endTimeMillis));
    }

    // Tải danh sách học kỳ và tự chọn học kỳ đang hoạt động
    private void loadSemesters() {
        SemesterHelper.loadAll(new SemesterHelper.Callback() {
            @Override
            public void onLoaded(List<Semester> list) {
                semesters.clear();
                semesters.addAll(list);
                List<String> names = new ArrayList<>();
                int activeIndex = 0;
                for (int i = 0; i < list.size(); i++) {
                    Semester s = list.get(i);
                    names.add(s.getName() != null ? s.getName() : "");
                    if (s.isActive()) activeIndex = i;
                }

                ArrayAdapter<String> adapter = new ArrayAdapter<>(CreateEditSurveyActivity.this,
                        android.R.layout.simple_spinner_item, names);
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spinnerSemester.setAdapter(adapter);

                if (!list.isEmpty()) {
                    spinnerSemester.setSelection(activeIndex);
                    loadCriteria(list.get(activeIndex).getId());
                } else {
                    setEmptyCriteriaAdapter();
                }
            }

            @Override
            public void onError(String message) {
                toast(message);
            }
        });
    }

    // Tải danh sách tiêu chí ĐRL của học kỳ được chọn
    private void loadCriteria(String semesterId) {
        if (TextUtils.isEmpty(semesterId) || semesterId.equals(loadedSemesterId)) return;
        loadedSemesterId = semesterId;
        final int token = ++criteriaRequestToken;

        db.collection(Constants.COL_CRITERIA)
                .whereEqualTo("semesterId", semesterId)
                .get()
                .addOnSuccessListener(query -> {
                    if (token != criteriaRequestToken) return;
                    criteria.clear();
                    for (DocumentSnapshot doc : query.getDocuments()) {
                        try {
                            Criterion c = doc.toObject(Criterion.class);
                            if (c != null) {
                                c.setId(doc.getId());
                                criteria.add(c);
                            }
                        } catch (Exception ignored) {}
                    }
                    criteria.sort((a, b) -> safe(a.getCode()).compareToIgnoreCase(safe(b.getCode())));

                    if (criteria.isEmpty()) {
                        setEmptyCriteriaAdapter();
                        return;
                    }
                    List<String> names = new ArrayList<>();
                    for (Criterion c : criteria) {
                        names.add((c.getCode() != null ? c.getCode() + " - " : "") + safe(c.getName()));
                    }
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(CreateEditSurveyActivity.this,
                            android.R.layout.simple_spinner_item, names);
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    spinnerCriterion.setAdapter(adapter);
                })
                .addOnFailureListener(e -> {
                    if (token != criteriaRequestToken) return;
                    loadedSemesterId = null;
                    setEmptyCriteriaAdapter();
                    toast("Lỗi tải tiêu chí: " + e.getMessage());
                });
    }

    // Gán danh sách rỗng khi học kỳ chưa có tiêu chí
    private void setEmptyCriteriaAdapter() {
        criteria.clear();
        List<String> empty = new ArrayList<>();
        empty.add("Không có tiêu chí");
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, empty);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCriterion.setAdapter(adapter);
    }

    // Hiển thị hộp thoại thêm hoặc sửa câu hỏi khảo sát
    private void showQuestionDialog(int editIndex) {
        boolean isEdit = editIndex >= 0 && editIndex < questionList.size();
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_question, null);
        EditText etQuestionText = view.findViewById(R.id.etQuestionText);
        RadioGroup rgQuestionType = view.findViewById(R.id.rgQuestionType);
        EditText etOptions = view.findViewById(R.id.etOptions);
        View tilOptions = view.findViewById(R.id.tilOptions);
        CheckBox cbRequired = view.findViewById(R.id.cbRequired);

        rgQuestionType.setOnCheckedChangeListener((group, checkedId) ->
                tilOptions.setVisibility(checkedId == R.id.rbText ? View.GONE : View.VISIBLE));

        // Đổ dữ liệu cũ nếu đang chỉnh sửa
        if (isEdit) {
            Question existing = questionList.get(editIndex);
            etQuestionText.setText(existing.getText());
            cbRequired.setChecked(existing.isRequired());
            if ("MULTIPLE_CHOICE".equals(existing.getType())) {
                rgQuestionType.check(R.id.rbMultipleChoice);
                tilOptions.setVisibility(View.VISIBLE);
            } else if ("TEXT".equals(existing.getType())) {
                rgQuestionType.check(R.id.rbText);
                tilOptions.setVisibility(View.GONE);
            } else {
                rgQuestionType.check(R.id.rbSingleChoice);
                tilOptions.setVisibility(View.VISIBLE);
            }
            if (existing.getOptions() != null && !existing.getOptions().isEmpty()) {
                etOptions.setText(TextUtils.join("\n", existing.getOptions()));
            }
        }

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
                .setView(view)
                .setPositiveButton(isEdit ? "Lưu" : "Thêm", null)
                .setNegativeButton("Hủy", (d, w) -> d.dismiss());

        if (isEdit) {
            builder.setNeutralButton("Xóa", (d, w) -> confirmDeleteQuestion(editIndex));
        }

        AlertDialog dialog = builder.create();
        dialog.show();

        // Chặn tự đóng hộp thoại khi dữ liệu nhập chưa hợp lệ
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String text = etQuestionText.getText() != null ? etQuestionText.getText().toString().trim() : "";
            if (TextUtils.isEmpty(text)) {
                etQuestionText.setError("Vui lòng nhập nội dung câu hỏi!");
                return;
            }

            int checkedId = rgQuestionType.getCheckedRadioButtonId();
            String type = "SINGLE_CHOICE";
            if (checkedId == R.id.rbMultipleChoice) {
                type = "MULTIPLE_CHOICE";
            } else if (checkedId == R.id.rbText) {
                type = "TEXT";
            }

            List<String> options = new ArrayList<>();
            if (!"TEXT".equals(type)) {
                String optStr = etOptions.getText() != null ? etOptions.getText().toString().trim() : "";
                if (!TextUtils.isEmpty(optStr)) {
                    String[] parts = optStr.split("\\r?\\n");
                    for (String p : parts) {
                        String trimmed = p.trim();
                        if (!TextUtils.isEmpty(trimmed)) {
                            options.add(trimmed);
                        }
                    }
                }
                if (options.size() < 2) {
                    etOptions.setError("Vui lòng nhập ít nhất 2 đáp án (mỗi đáp án 1 dòng)");
                    return;
                }
            }

            if (isEdit) {
                Question q = questionList.get(editIndex);
                q.setText(text);
                q.setType(type);
                q.setOptions(options);
                q.setRequired(cbRequired.isChecked());
            } else {
                questionList.add(new Question(UUID.randomUUID().toString(), text, type, options, cbRequired.isChecked()));
            }
            renderQuestionsList();
            dialog.dismiss();
        });
    }

    // Xác nhận xóa một câu hỏi khỏi danh sách
    private void confirmDeleteQuestion(int index) {
        if (index < 0 || index >= questionList.size()) return;
        DialogHelper.confirm(this, "Xóa câu hỏi",
                "Bạn muốn xóa câu hỏi số " + (index + 1) + "?",
                () -> {
                    if (index >= 0 && index < questionList.size()) {
                        questionList.remove(index);
                        renderQuestionsList();
                    }
                });
    }

    // Vẽ lại danh sách câu hỏi trên giao diện
    private void renderQuestionsList() {
        layoutQuestionsContainer.removeAllViews();
        if (questionList.isEmpty()) {
            tvNoQuestions.setVisibility(View.VISIBLE);
            return;
        }
        tvNoQuestions.setVisibility(View.GONE);

        int primaryColor = ContextCompat.getColor(this, R.color.primary_text);
        int secondaryColor = ContextCompat.getColor(this, R.color.text_secondary);

        for (int i = 0; i < questionList.size(); i++) {
            Question q = questionList.get(i);
            View v = LayoutInflater.from(this)
                    .inflate(android.R.layout.simple_list_item_2, layoutQuestionsContainer, false);
            TextView text1 = v.findViewById(android.R.id.text1);
            TextView text2 = v.findViewById(android.R.id.text2);

            text1.setText((i + 1) + ". " + q.getText() + (q.isRequired() ? " *" : ""));
            text1.setTextColor(primaryColor);
            text1.setTextSize(15);

            String typeLabel = "SINGLE_CHOICE".equals(q.getType()) ? "Trắc nghiệm chọn 1"
                    : "MULTIPLE_CHOICE".equals(q.getType()) ? "Trắc nghiệm chọn nhiều" : "Tự luận";
            String optionNote = !"TEXT".equals(q.getType())
                    ? " (" + q.getOptions().size() + " đáp án)" : "";
            text2.setText("Dạng: " + typeLabel + optionNote + " · Chạm để sửa/xóa");
            text2.setTextColor(secondaryColor);

            final int index = i;
            v.setOnClickListener(view -> showQuestionDialog(index));
            layoutQuestionsContainer.addView(v);
        }
    }

    // Kiểm tra hợp lệ và lưu khảo sát lên Firestore
    private void saveSurvey() {
        if (currentUser == null) {
            toast("Đang tải thông tin người dùng, vui lòng thử lại!");
            return;
        }

        int semPos = spinnerSemester.getSelectedItemPosition();
        if (semesters.isEmpty() || semPos < 0 || semPos >= semesters.size()) {
            toast("Vui lòng chọn học kỳ áp dụng!");
            return;
        }

        int critPos = spinnerCriterion.getSelectedItemPosition();
        if (criteria.isEmpty() || critPos < 0 || critPos >= criteria.size()) {
            toast("Học kỳ này chưa có tiêu chí ĐRL, vui lòng tạo tiêu chí trước!");
            return;
        }

        String title = etTitle.getText() != null ? etTitle.getText().toString().trim() : "";
        String description = etDescription.getText() != null ? etDescription.getText().toString().trim() : "";
        String pointsStr = etPoints.getText() != null ? etPoints.getText().toString().trim() : "";

        etTitle.setError(null);
        etPoints.setError(null);

        if (TextUtils.isEmpty(title)) {
            etTitle.setError("Vui lòng nhập tiêu đề khảo sát");
            etTitle.requestFocus();
            return;
        }

        int points;
        try {
            points = Integer.parseInt(pointsStr);
        } catch (NumberFormatException e) {
            etPoints.setError("Vui lòng nhập số điểm hợp lệ");
            etPoints.requestFocus();
            return;
        }
        if (points <= 0 || points > Constants.DRL_MAX_TOTAL) {
            etPoints.setError("Điểm cộng phải từ 1 đến " + Constants.DRL_MAX_TOTAL);
            etPoints.requestFocus();
            return;
        }

        if (endTimeMillis <= startTimeMillis) {
            toast("Thời gian kết thúc phải lớn hơn thời gian bắt đầu!");
            return;
        }
        if (endTimeMillis <= System.currentTimeMillis()) {
            toast("Thời gian kết thúc phải nằm ở tương lai!");
            return;
        }
        if (questionList.isEmpty()) {
            toast("Khảo sát cần có ít nhất 1 câu hỏi!");
            return;
        }

        Semester selectedSemester = semesters.get(semPos);
        Criterion selectedCriterion = criteria.get(critPos);
        boolean isAdmin = Constants.ROLE_ADMIN.equals(currentUser.getRole());

        DocumentReference ref = db.collection(Constants.COL_SURVEYS).document();
        Survey s = new Survey();
        s.setId(ref.getId());
        s.setTitle(title);
        s.setDescription(description);
        s.setPoints(points);
        s.setPointType(Constants.POINT_TYPE_DRL);
        s.setSemesterId(selectedSemester.getId());
        s.setCriterionId(selectedCriterion.getId());
        s.setCriterionName(selectedCriterion.getName());
        s.setStartTime(startTimeMillis);
        s.setEndTime(endTimeMillis);
        s.setCreatedAt(System.currentTimeMillis());
        s.setQuestions(new ArrayList<>(questionList));
        s.setCreatedByUid(currentUser.getUid());
        s.setCreatedByName(currentUser.getFullName());
        s.setCreatedByRole(currentUser.getRole());
        s.setStatus(isAdmin ? Constants.SURVEY_STATUS_APPROVED : Constants.SURVEY_STATUS_PENDING);

        btnSaveSurvey.setEnabled(false);
        ref.set(s)
                .addOnSuccessListener(unused -> {
                    if (isAdmin) {
                        notifyAllStudents(s);
                        toast("Đã phát hành khảo sát thành công!");
                    } else {
                        toast("Đã gửi đề xuất khảo sát thành công!");
                    }
                    finish();
                })
                .addOnFailureListener(e -> {
                    btnSaveSurvey.setEnabled(true);
                    toast("Lỗi lưu khảo sát: " + e.getMessage());
                });
    }

    // Gửi thông báo in-app đến toàn bộ sinh viên khi Admin phát hành trực tiếp
    private void notifyAllStudents(Survey survey) {
        String title = "Khảo sát cộng điểm mới!";
        String body = "Khảo sát \"" + survey.getTitle() + "\" đã được phát hành. Tham gia ngay để cộng +"
                + survey.getPoints() + " điểm ĐRL!";

        db.collection(Constants.COL_USERS)
                .whereEqualTo("role", Constants.ROLE_STUDENT)
                .get()
                .addOnSuccessListener(snapshots -> {
                    long now = System.currentTimeMillis();
                    WriteBatch batch = db.batch();
                    int count = 0;

                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        User u = doc.toObject(User.class);
                        if (u == null || !u.isActive()) continue;
                        DocumentReference notifRef = db.collection(Constants.COL_NOTIFICATIONS).document();
                        AppNotification notif = new AppNotification(
                                notifRef.getId(), doc.getId(), title, body, "SURVEY", now);
                        batch.set(notifRef, notif);
                        count++;

                        if (count == 450) {
                            batch.commit();
                            batch = db.batch();
                            count = 0;
                        }
                    }
                    if (count > 0) {
                        batch.commit();
                    }
                });
    }

    // Chuỗi an toàn
    private String safe(String s) {
        return s != null ? s : "";
    }

    // Hiển thị thông báo ngắn
    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}