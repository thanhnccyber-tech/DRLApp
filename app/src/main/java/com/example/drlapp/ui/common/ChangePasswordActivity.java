package com.example.drlapp.ui.common;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.drlapp.R;
import com.example.drlapp.utils.AuthHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

// Màn hình đổi mật khẩu người dùng
public class ChangePasswordActivity extends AppCompatActivity {

    // Khai báo View giao diện
    private TextInputEditText edtCurrentPassword;
    private TextInputEditText edtNewPassword;
    private TextInputEditText edtConfirmPassword;
    private MaterialButton btnUpdate;
    private ProgressBar progressBar;
    private FirebaseUser currentUser;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_change_password);

        // Lấy người dùng hiện tại
        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            AuthHelper.logout(this);
            finish();
            return;
        }

        // Cấu hình Toolbar
        MaterialToolbar toolbar = findViewById(R.id.toolbarChangePassword);
        toolbar.setNavigationOnClickListener(v -> finish());

        // Ánh xạ View
        edtCurrentPassword = findViewById(R.id.edtCurrentPassword);
        edtNewPassword = findViewById(R.id.edtNewPassword);
        edtConfirmPassword = findViewById(R.id.edtConfirmPassword);
        btnUpdate = findViewById(R.id.btnUpdatePassword);
        progressBar = findViewById(R.id.progressChangePassword);

        // Sự kiện đổi mật khẩu
        btnUpdate.setOnClickListener(v -> changePassword());
    }

    // Thực hiện xác thực và đổi mật khẩu trên Firebase Auth
    private void changePassword() {
        String currentPassword = valueOf(edtCurrentPassword);
        String newPassword = valueOf(edtNewPassword);
        String confirmPassword = valueOf(edtConfirmPassword);

        if (TextUtils.isEmpty(currentPassword)) {
            edtCurrentPassword.setError("Vui lòng nhập mật khẩu hiện tại");
            edtCurrentPassword.requestFocus();
            return;
        }
        if (newPassword.length() < 6) {
            edtNewPassword.setError("Mật khẩu mới phải có ít nhất 6 ký tự");
            edtNewPassword.requestFocus();
            return;
        }
        if (newPassword.equals(currentPassword)) {
            edtNewPassword.setError("Mật khẩu mới phải khác mật khẩu hiện tại");
            edtNewPassword.requestFocus();
            return;
        }
        if (!newPassword.equals(confirmPassword)) {
            edtConfirmPassword.setError("Mật khẩu xác nhận không khớp");
            edtConfirmPassword.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(currentUser.getEmail())) {
            Toast.makeText(this, "Tài khoản này không đăng nhập bằng email và mật khẩu.", Toast.LENGTH_LONG).show();
            return;
        }

        setBusy(true);
        currentUser.reauthenticate(EmailAuthProvider.getCredential(currentUser.getEmail(), currentPassword))
                .addOnSuccessListener(result -> currentUser.updatePassword(newPassword)
                        .addOnSuccessListener(unused -> {
                            setBusy(false);
                            Toast.makeText(this, "Đổi mật khẩu thành công.", Toast.LENGTH_LONG).show();
                            setResult(RESULT_OK);
                            finish();
                        })
                        .addOnFailureListener(error -> {
                            setBusy(false);
                            Toast.makeText(this, "Không thể cập nhật mật khẩu: " + error.getLocalizedMessage(), Toast.LENGTH_LONG).show();
                        }))
                .addOnFailureListener(error -> {
                    setBusy(false);
                    edtCurrentPassword.setError("Mật khẩu hiện tại không chính xác");
                    edtCurrentPassword.requestFocus();
                });
    }

    // Trạng thái xử lý
    private void setBusy(boolean busy) {
        progressBar.setVisibility(busy ? View.VISIBLE : View.GONE);
        btnUpdate.setEnabled(!busy);
    }

    // Lấy chuỗi text an toàn
    private String valueOf(TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString();
    }
}
