package com.example.drlapp.ui.student;

import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.drlapp.R;
import com.example.drlapp.models.Question;
import com.example.drlapp.models.Semester;
import com.example.drlapp.models.Survey;
import com.example.drlapp.models.SurveyResponse;
import com.example.drlapp.models.User;
import com.example.drlapp.ui.common.SurveyAdapter;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.ScoreHelper;
import com.example.drlapp.utils.UserSession;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Màn hình làm bài khảo sát cộng điểm dành cho Sinh viên
public class TakeSurveyActivity extends AppCompatActivity {

    // Khai báo View giao diện
    private TextView tvTitle, tvDescription, tvPointsBadge, tvCriterion;
    private LinearLayout layoutQuestions;
    private Button btnSubmitSurvey;

    // Khai báo dữ liệu Firebase và khảo sát
    private FirebaseFirestore db;
    private User currentUser;
    private Survey currentSurvey;
    private String surveyId;
    private boolean alreadySubmitted = false;
    private boolean isSubmitting = false;

    // Lưu tham chiếu View của từng câu hỏi theo khóa
    private final Map<String, View> questionViewsMap = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_take_survey);

        db = FirebaseFirestore.getInstance();
        surveyId = getIntent().getStringExtra("SURVEY_ID");
        if (TextUtils.isEmpty(surveyId)) {
            toast("Không tìm thấy khảo sát");
            finish();
            return;
        }

        // Cấu hình Toolbar
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        // Ánh xạ View giao diện
        tvTitle = findViewById(R.id.tvTitle);
        tvDescription = findViewById(R.id.tvDescription);
        tvPointsBadge = findViewById(R.id.tvPointsBadge);
        tvCriterion = findViewById(R.id.tvCriterion);
        layoutQuestions = findViewById(R.id.layoutQuestions);
        btnSubmitSurvey = findViewById(R.id.btnSubmitSurvey);

        // Khóa nút nộp cho đến khi kiểm tra xong trạng thái
        styleSubmitButton("Đang tải khảo sát...", false);
        btnSubmitSurvey.setOnClickListener(v -> submitSurveyResponse());

        // Tải thông tin người dùng hiện tại
        UserSession.load(new UserSession.Callback() {
            @Override
            public void onLoaded(User user) {
                currentUser = user;
                checkAlreadySubmitted();
            }

            @Override
            public void onError(String message) {
                toast(message);
                finish();
            }
        });
    }

    // Kiểm tra sinh viên đã nộp bài khảo sát này trước đó chưa
    private void checkAlreadySubmitted() {
        String docId = surveyId + "_" + currentUser.getUid();
        db.collection(Constants.COL_SURVEY_RESPONSES).document(docId).get()
                .addOnSuccessListener(doc -> {
                    alreadySubmitted = doc.exists();
                    if (alreadySubmitted) {
                        Toast.makeText(this, "Bạn đã nhận điểm thưởng từ khảo sát này trước đó.",
                                Toast.LENGTH_LONG).show();
                    }
                    loadSurveyData();
                })
                .addOnFailureListener(e -> {
                    // Không cho nộp khi chưa xác minh được trạng thái để tránh ghi đè kết quả cũ
                    toast("Không thể kiểm tra trạng thái nộp bài: " + e.getMessage());
                    finish();
                });
    }

    // Tải chi tiết bài khảo sát từ Firestore
    private void loadSurveyData() {
        db.collection(Constants.COL_SURVEYS).document(surveyId).get()
                .addOnSuccessListener(doc -> {
                    try {
                        currentSurvey = doc.exists() ? doc.toObject(Survey.class) : null;
                    } catch (Exception e) {
                        currentSurvey = null;
                    }
                    if (currentSurvey == null) {
                        toast("Khảo sát không tồn tại hoặc lỗi định dạng dữ liệu");
                        finish();
                        return;
                    }
                    currentSurvey.setId(doc.getId());
                    applySurveyState();
                })
                .addOnFailureListener(e -> {
                    toast("Lỗi tải khảo sát: " + e.getMessage());
                    finish();
                });
    }

    // Kiểm tra điều kiện mở bài và hiển thị giao diện tương ứng
    private void applySurveyState() {
        long now = System.currentTimeMillis();
        boolean isApproved = Constants.SURVEY_STATUS_APPROVED.equals(currentSurvey.getStatus());
        boolean isOngoing = SurveyAdapter.isSurveyOngoing(currentSurvey, now);
        List<Question> questions = currentSurvey.getQuestions();
        boolean hasQuestions = questions != null && !questions.isEmpty();

        boolean canSubmit = !alreadySubmitted && isApproved && isOngoing && hasQuestions;
        bindSurveyInfo(canSubmit);

        if (alreadySubmitted) {
            styleSubmitButton("Bạn đã hoàn thành khảo sát này!", false);
        } else if (!isApproved) {
            styleSubmitButton("Khảo sát chưa phát hành hoặc đã đóng", false);
        } else if (SurveyAdapter.isSurveyUpcoming(currentSurvey, now)) {
            styleSubmitButton("Khảo sát chưa đến giờ mở", false);
        } else if (SurveyAdapter.isSurveyExpired(currentSurvey, now)) {
            styleSubmitButton("Khảo sát đã hết hạn", false);
        } else if (!hasQuestions) {
            styleSubmitButton("Khảo sát chưa có câu hỏi", false);
        } else {
            styleSubmitButton("Nộp bài & Nhận điểm ĐRL", true);
        }
    }

    // Gán thông tin khảo sát và tạo danh sách View câu hỏi
    private void bindSurveyInfo(boolean inputsEnabled) {
        tvTitle.setText(currentSurvey.getTitle() != null ? currentSurvey.getTitle() : "");
        if (TextUtils.isEmpty(currentSurvey.getDescription())) {
            tvDescription.setVisibility(View.GONE);
        } else {
            tvDescription.setVisibility(View.VISIBLE);
            tvDescription.setText(currentSurvey.getDescription());
        }

        String pointLabel = SurveyAdapter.formatPointType(currentSurvey.getPointType());
        tvPointsBadge.setText("+" + currentSurvey.getPoints() + " " + pointLabel);
        tvCriterion.setText("Tiêu chí: " + (!TextUtils.isEmpty(currentSurvey.getCriterionName())
                ? currentSurvey.getCriterionName() : "Chưa chọn"));

        layoutQuestions.removeAllViews();
        questionViewsMap.clear();

        List<Question> questions = currentSurvey.getQuestions();
        if (questions == null || questions.isEmpty()) {
            toast("Khảo sát này chưa có câu hỏi nào");
            return;
        }

        for (int i = 0; i < questions.size(); i++) {
            Question q = questions.get(i);
            View qView = createQuestionView(i + 1, q, inputsEnabled);
            String qKey = q.getId() != null ? q.getId() : String.valueOf(i);
            questionViewsMap.put(qKey, qView);
            layoutQuestions.addView(qView);

            // Vạch ngăn cách giữa các câu hỏi
            if (i < questions.size() - 1) {
                View divider = new View(this);
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, dp(1));
                params.topMargin = dp(8);
                params.bottomMargin = dp(8);
                divider.setLayoutParams(params);
                divider.setBackgroundColor(ContextCompat.getColor(this, R.color.card_stroke));
                layoutQuestions.addView(divider);
            }
        }
    }

    // Dựng giao diện động cho từng loại câu hỏi
    private View createQuestionView(int index, Question q, boolean enabled) {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(0, dp(8), 0, dp(8));

        TextView tvQText = new TextView(this);
        tvQText.setText(index + ". " + (q.getText() != null ? q.getText() : "") + (q.isRequired() ? " *" : ""));
        tvQText.setTextColor(ContextCompat.getColor(this, R.color.primary_text));
        tvQText.setTextSize(15);
        tvQText.setTypeface(null, Typeface.BOLD);
        container.addView(tvQText);

        if ("SINGLE_CHOICE".equals(q.getType())) {
            RadioGroup rg = new RadioGroup(this);
            rg.setOrientation(RadioGroup.VERTICAL);
            List<String> options = q.getOptions();
            if (options != null) {
                for (String opt : options) {
                    RadioButton rb = new RadioButton(this);
                    rb.setId(View.generateViewId());
                    rb.setText(opt);
                    rb.setTextSize(14);
                    rb.setEnabled(enabled);
                    rg.addView(rb);
                }
            }
            container.addView(rg);
            container.setTag(rg);
        } else if ("MULTIPLE_CHOICE".equals(q.getType())) {
            LinearLayout cbLayout = new LinearLayout(this);
            cbLayout.setOrientation(LinearLayout.VERTICAL);
            List<String> options = q.getOptions();
            if (options != null) {
                for (String opt : options) {
                    CheckBox cb = new CheckBox(this);
                    cb.setText(opt);
                    cb.setTextSize(14);
                    cb.setEnabled(enabled);
                    cbLayout.addView(cb);
                }
            }
            container.addView(cbLayout);
            container.setTag(cbLayout);
        } else {
            TextInputLayout til = new TextInputLayout(this);
            TextInputEditText edt = new TextInputEditText(this);
            edt.setHint("Nhập câu trả lời...");
            edt.setEnabled(enabled);
            til.addView(edt);
            container.addView(til);
            container.setTag(edt);
        }

        return container;
    }

    // Kiểm tra đáp án và nộp bài bằng Transaction để tránh nộp trùng
    private void submitSurveyResponse() {
        if (isSubmitting || alreadySubmitted || currentSurvey == null || currentUser == null) return;

        if (!SurveyAdapter.isSurveyOngoing(currentSurvey, System.currentTimeMillis())) {
            toast("Khảo sát hiện không còn trong thời gian mở.");
            applySurveyState();
            return;
        }

        List<Question> questions = currentSurvey.getQuestions();
        if (questions == null || questions.isEmpty()) {
            toast("Khảo sát chưa có câu hỏi nào.");
            return;
        }

        Map<String, Object> answersMap = new HashMap<>();
        for (int i = 0; i < questions.size(); i++) {
            Question q = questions.get(i);
            String qKey = q.getId() != null ? q.getId() : String.valueOf(i);
            View qView = questionViewsMap.get(qKey);
            if (qView == null) continue;

            Object tagView = qView.getTag();
            if (tagView instanceof RadioGroup) {
                RadioGroup rg = (RadioGroup) tagView;
                int checkedId = rg.getCheckedRadioButtonId();
                if (checkedId == -1) {
                    if (q.isRequired()) {
                        toast("Vui lòng trả lời câu " + (i + 1));
                        return;
                    }
                    answersMap.put(qKey, "");
                } else {
                    RadioButton rb = rg.findViewById(checkedId);
                    answersMap.put(qKey, rb != null ? rb.getText().toString() : "");
                }
            } else if (tagView instanceof LinearLayout) {
                LinearLayout cbLayout = (LinearLayout) tagView;
                List<String> selectedOpts = new ArrayList<>();
                for (int c = 0; c < cbLayout.getChildCount(); c++) {
                    View child = cbLayout.getChildAt(c);
                    if (child instanceof CheckBox && ((CheckBox) child).isChecked()) {
                        selectedOpts.add(((CheckBox) child).getText().toString());
                    }
                }
                if (q.isRequired() && selectedOpts.isEmpty()) {
                    toast("Vui lòng chọn ít nhất 1 đáp án ở câu " + (i + 1));
                    return;
                }
                answersMap.put(qKey, selectedOpts);
            } else if (tagView instanceof EditText) {
                EditText edt = (EditText) tagView;
                String text = edt.getText() != null ? edt.getText().toString().trim() : "";
                if (q.isRequired() && TextUtils.isEmpty(text)) {
                    toast("Vui lòng trả lời câu " + (i + 1));
                    return;
                }
                answersMap.put(qKey, text);
            }
        }

        isSubmitting = true;
        styleSubmitButton("Đang nộp bài...", false);

        String responseDocId = currentSurvey.getId() + "_" + currentUser.getUid();
        SurveyResponse resp = new SurveyResponse();
        resp.setId(responseDocId);
        resp.setSurveyId(currentSurvey.getId());
        resp.setSurveyTitle(currentSurvey.getTitle());
        resp.setStudentUid(currentUser.getUid());
        resp.setStudentId(currentUser.getStudentId());
        resp.setStudentName(currentUser.getFullName());
        resp.setAnswers(answersMap);
        resp.setPointsAwarded(currentSurvey.getPoints());
        resp.setSubmittedAt(System.currentTimeMillis());
        resp.setSemesterId(currentSurvey.getSemesterId());
        resp.setCriterionId(currentSurvey.getCriterionId());
        resp.setCriterionName(currentSurvey.getCriterionName());
        resp.setPointType(currentSurvey.getPointType());

        DocumentReference respRef = db.collection(Constants.COL_SURVEY_RESPONSES).document(responseDocId);
        db.runTransaction(transaction -> {
            DocumentSnapshot snap = transaction.get(respRef);
            if (snap.exists()) {
                throw new IllegalStateException("ALREADY_SUBMITTED");
            }
            transaction.set(respRef, resp);
            return null;
        }).addOnSuccessListener(unused -> {
            alreadySubmitted = true;
            syncScoresAndNotify();
        }).addOnFailureListener(e -> {
            isSubmitting = false;
            if (e.getMessage() != null && e.getMessage().contains("ALREADY_SUBMITTED")) {
                alreadySubmitted = true;
                styleSubmitButton("Bạn đã hoàn thành khảo sát này!", false);
                toast("Bạn đã nộp bài khảo sát này trước đó.");
            } else {
                styleSubmitButton("Nộp bài & Nhận điểm ĐRL", true);
                toast("Lỗi nộp bài: " + e.getMessage());
            }
        });
    }

    // Đồng bộ lại điểm rèn luyện sau khi nộp bài khảo sát
    private void syncScoresAndNotify() {
        if (TextUtils.isEmpty(currentSurvey.getSemesterId())) {
            finishAndShowDialog();
            return;
        }
        Semester s = new Semester();
        s.setId(currentSurvey.getSemesterId());
        ScoreHelper.loadAndSync(currentUser, s, new ScoreHelper.Callback() {
            @Override
            public void onResult(ScoreHelper.Result result) {
                if (result.syncTask != null) {
                    result.syncTask.addOnCompleteListener(t -> finishAndShowDialog());
                } else {
                    finishAndShowDialog();
                }
            }

            @Override
            public void onError(String message) {
                finishAndShowDialog();
            }
        });
    }

    // Hiển thị hộp thoại chúc mừng nếu màn hình còn đang mở
    private void finishAndShowDialog() {
        if (isFinishing() || isDestroyed()) return;
        String pointLabel = SurveyAdapter.formatPointType(currentSurvey.getPointType());
        new MaterialAlertDialogBuilder(this)
                .setTitle("Chúc mừng!")
                .setMessage("Bạn đã hoàn thành bài khảo sát và được cộng +"
                        + currentSurvey.getPoints() + " điểm " + pointLabel + " vào bảng điểm!")
                .setPositiveButton("Đóng", (dialog, which) -> finish())
                .setCancelable(false)
                .show();
    }

    // Cập nhật trạng thái và màu nút nộp bài
    private void styleSubmitButton(String label, boolean enabled) {
        btnSubmitSurvey.setText(label);
        btnSubmitSurvey.setEnabled(enabled);
        int bgColor = ContextCompat.getColor(this, enabled ? R.color.blue_primary : R.color.grey_chip);
        int textColor = ContextCompat.getColor(this, enabled ? R.color.white : R.color.grey_text);
        btnSubmitSurvey.setBackgroundTintList(ColorStateList.valueOf(bgColor));
        btnSubmitSurvey.setTextColor(textColor);
    }

    // Đổi đơn vị dp sang px
    private int dp(int value) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics());
    }

    // Hiển thị thông báo ngắn
    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}