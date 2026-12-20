package com.example.drlapp.ui.common;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Patterns;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.drlapp.R;
import com.example.drlapp.models.User;
import com.example.drlapp.utils.AuthHelper;
import com.example.drlapp.utils.Constants;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

/** Trang xem và cập nhật thông tin hồ sơ của người dùng đang đăng nhập. */
public class PersonalInfoActivity extends AppCompatActivity {

    private TextInputEditText edtFullName;
    private TextInputEditText edtStudentId;
    private TextInputEditText edtEmail;
    private TextInputEditText edtEmailPassword;
    private TextInputEditText edtClassName;
    private TextInputEditText edtFaculty;
    private TextInputEditText edtCohort;
    private TextInputLayout tilEmailPassword;
    private MaterialButton btnSave;
    private ProgressBar progressBar;
    private android.widget.TextView tvPersonalInfoHint;

    private FirebaseUser currentUser;
    private FirebaseFirestore db;
    private String originalEmail = "";
    private String currentUserRole = "";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_personal_info);

        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            AuthHelper.logout(this);
            finish();
            return;
        }
        db = FirebaseFirestore.getInstance();

        MaterialToolbar toolbar = findViewById(R.id.toolbarPersonalInfo);
        toolbar.setNavigationOnClickListener(v -> finish());

        edtFullName = findViewById(R.id.edtFullName);
        edtStudentId = findViewById(R.id.edtStudentId);
        edtEmail = findViewById(R.id.edtEmail);
        edtEmailPassword = findViewById(R.id.edtEmailPassword);
        edtClassName = findViewById(R.id.edtClassName);
        edtFaculty = findViewById(R.id.edtFaculty);
        edtCohort = findViewById(R.id.edtCohort);
        tilEmailPassword = findViewById(R.id.tilEmailPassword);
        btnSave = findViewById(R.id.btnSavePersonalInfo);
        progressBar = findViewById(R.id.progressPersonalInfo);
        tvPersonalInfoHint = findViewById(R.id.tvPersonalInfoHint);

        edtEmail.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (isStudentRole(currentUserRole)) return;
                boolean emailChanged = !s.toString().trim().equalsIgnoreCase(originalEmail);
                tilEmailPassword.setVisibility(emailChanged ? View.VISIBLE : View.GONE);
                if (!emailChanged && edtEmailPassword != null) edtEmailPassword.setText("");
            }
            @Override public void afterTextChanged(Editable s) { }
        });

        btnSave.setOnClickListener(v -> saveProfile());
        loadProfile();
    }

    private void loadProfile() {
        setBusy(true);
        db.collection(Constants.COL_USERS).document(currentUser.getUid())
                .get()
                .addOnSuccessListener(document -> {
                    setBusy(false);
                    if (!document.exists()) {
                        Toast.makeText(this, "Không tìm thấy hồ sơ người dùng.", Toast.LENGTH_LONG).show();
                        return;
                    }
                    User user = document.toObject(User.class);
                    if (user == null) {
                        Toast.makeText(this, "Dữ liệu hồ sơ không hợp lệ.", Toast.LENGTH_LONG).show();
                        return;
                    }

                    currentUserRole = user.getRole();

                    setText(edtFullName, user.getFullName());
                    setText(edtStudentId, user.getStudentId());
                    originalEmail = firstNonEmpty(currentUser.getEmail(), user.getEmail());
                    setText(edtEmail, originalEmail);
                    setText(edtClassName, user.getClassName());
                    setText(edtFaculty, user.getFaculty());
                    setText(edtCohort, user.getCohort());

                    android.widget.TextView tvRole = findViewById(R.id.tvRole);
                    tvRole.setText(displayRole(user.getRole()));
                    android.widget.TextView tvAccountStatus = findViewById(R.id.tvAccountStatus);
                    tvAccountStatus.setText(user.isActive() ? "Đang hoạt động" : "Đã bị khóa");
                    tvAccountStatus.setTextColor(getColor(user.isActive() ? R.color.green_ok : R.color.red_err));
                    tilEmailPassword.setVisibility(View.GONE);

                    if (isStudentRole(currentUserRole)) {
                        makeReadOnly();
                    }
                })
                .addOnFailureListener(error -> {
                    setBusy(false);
                    Toast.makeText(this, "Không thể tải hồ sơ: " + error.getLocalizedMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private boolean isStudentRole(String role) {
        if (TextUtils.isEmpty(role)) return true;
        String normalized = role.trim().toLowerCase(java.util.Locale.ROOT);
        return normalized.equals("student") || normalized.equals("sv") || normalized.equals("sinh viên");
    }

    private void makeReadOnly() {
        setFieldReadOnly(edtFullName);
        setFieldReadOnly(edtStudentId);
        setFieldReadOnly(edtEmail);
        setFieldReadOnly(edtClassName);
        setFieldReadOnly(edtFaculty);
        setFieldReadOnly(edtCohort);

        if (btnSave != null) btnSave.setVisibility(View.GONE);
        if (tilEmailPassword != null) tilEmailPassword.setVisibility(View.GONE);
        if (tvPersonalInfoHint != null) {
            tvPersonalInfoHint.setText("Thông tin cá nhân của sinh viên do nhà trường quản lý và không thể tự chỉnh sửa.");
        }
    }

    private void setFieldReadOnly(TextInputEditText editText) {
        if (editText == null) return;
        editText.setEnabled(false);
        editText.setFocusable(false);
        editText.setFocusableInTouchMode(false);
        editText.setLongClickable(false);
    }

    private void saveProfile() {
        if (isStudentRole(currentUserRole)) {
            Toast.makeText(this, "Thông tin cá nhân của sinh viên không được phép chỉnh sửa.", Toast.LENGTH_SHORT).show();
            return;
        }

        String fullName = valueOf(edtFullName);
        String studentId = valueOf(edtStudentId);
        String newEmail = valueOf(edtEmail);
        String className = valueOf(edtClassName);
        String faculty = valueOf(edtFaculty);
        String cohort = valueOf(edtCohort);

        if (TextUtils.isEmpty(fullName)) {
            edtFullName.setError("Vui lòng nhập họ và tên");
            edtFullName.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(studentId)) {
            edtStudentId.setError("Vui lòng nhập mã sinh viên");
            edtStudentId.requestFocus();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(newEmail).matches()) {
            edtEmail.setError("Email không hợp lệ");
            edtEmail.requestFocus();
            return;
        }

        boolean emailChanged = !newEmail.equalsIgnoreCase(originalEmail);
        Map<String, Object> updates = new HashMap<>();
        updates.put("fullName", fullName);
        updates.put("studentId", studentId);
        updates.put("email", newEmail);
        updates.put("className", className);
        updates.put("faculty", faculty);
        updates.put("cohort", cohort);

        if (emailChanged) {
            String currentPassword = rawValueOf(edtEmailPassword);
            if (TextUtils.isEmpty(currentPassword)) {
                edtEmailPassword.setError("Nhập mật khẩu hiện tại để xác nhận đổi email");
                edtEmailPassword.requestFocus();
                return;
            }
            if (currentUser.getEmail() == null) {
                Toast.makeText(this, "Tài khoản hiện tại không hỗ trợ cập nhật email bằng mật khẩu.", Toast.LENGTH_LONG).show();
                return;
            }
            setBusy(true);
            currentUser.reauthenticate(EmailAuthProvider.getCredential(currentUser.getEmail(), currentPassword))
                    .addOnSuccessListener(result -> currentUser.updateEmail(newEmail)
                            .addOnSuccessListener(unused -> saveUserDocument(updates, true))
                            .addOnFailureListener(error -> {
                                setBusy(false);
                                Toast.makeText(this, "Không thể cập nhật email: " + error.getLocalizedMessage(), Toast.LENGTH_LONG).show();
                            }))
                    .addOnFailureListener(error -> {
                        setBusy(false);
                        Toast.makeText(this, "Xác thực thất bại. Hãy kiểm tra mật khẩu hiện tại.", Toast.LENGTH_LONG).show();
                    });
        } else {
            setBusy(true);
            saveUserDocument(updates, false);
        }
    }

    private void saveUserDocument(Map<String, Object> updates, boolean emailWasChanged) {
        db.collection(Constants.COL_USERS).document(currentUser.getUid())
                .update(updates)
                .addOnSuccessListener(unused -> {
                    setBusy(false);
                    originalEmail = valueOf(edtEmail);
                    edtEmailPassword.setText("");
                    tilEmailPassword.setVisibility(View.GONE);
                    Toast.makeText(this, "Đã lưu thông tin cá nhân.", Toast.LENGTH_SHORT).show();
                    setResult(RESULT_OK);
                    finish();
                })
                .addOnFailureListener(error -> {
                    setBusy(false);
                    String message = emailWasChanged
                            ? "Email đăng nhập đã đổi, nhưng chưa lưu được hồ sơ. Hãy mở lại trang và lưu lại thông tin."
                            : "Không thể lưu thông tin: " + error.getLocalizedMessage();
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                });
    }

    private void setBusy(boolean busy) {
        progressBar.setVisibility(busy ? View.VISIBLE : View.GONE);
        btnSave.setEnabled(!busy);
    }

    private void setText(TextInputEditText editText, String value) {
        editText.setText(value == null ? "" : value);
    }

    private String valueOf(TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }

    private String rawValueOf(TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString();
    }

    private String displayRole(String role) {
        if (TextUtils.isEmpty(role)) return "Sinh viên";
        String normalized = role.trim().toLowerCase(java.util.Locale.ROOT);
        if (normalized.equals("student") || normalized.equals("sv")) return "Sinh viên";
        if (normalized.equals("organizer") || normalized.equals("event_organizer")) return "Ban tổ chức";
        if (normalized.equals("admin") || normalized.equals("administrator")) return "Quản trị viên";
        return role;
    }

    private String firstNonEmpty(String first, String second) {
        if (!TextUtils.isEmpty(first)) return first;
        return second == null ? "" : second;
    }
}
