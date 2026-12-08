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

/** Trang đổi mật khẩu: xác thực mật khẩu hiện tại trước khi cập nhật mật khẩu mới. */
public class ChangePasswordActivity extends AppCompatActivity {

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

        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            AuthHelper.logout(this);
            finish();
            return;
        }

        MaterialToolbar toolbar = findViewById(R.id.toolbarChangePassword);
        toolbar.setNavigationOnClickListener(v -> finish());

        edtCurrentPassword = findViewById(R.id.edtCurrentPassword);
        edtNewPassword = findViewById(R.id.edtNewPassword);
        edtConfirmPassword = findViewById(R.id.edtConfirmPassword);
        btnUpdate = findViewById(R.id.btnUpdatePassword);
        progressBar = findViewById(R.id.progressChangePassword);
        btnUpdate.setOnClickListener(v -> changePassword());
    }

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

    private void setBusy(boolean busy) {
        progressBar.setVisibility(busy ? View.VISIBLE : View.GONE);
        btnUpdate.setEnabled(!busy);
    }

    private String valueOf(TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString();
    }
}
