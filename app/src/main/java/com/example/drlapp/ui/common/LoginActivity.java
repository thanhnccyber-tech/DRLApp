package com.example.drlapp.ui.common;

import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.drlapp.R;
import com.example.drlapp.utils.AuthHelper;
import com.example.drlapp.utils.DialogHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

// Màn hình đăng nhập tài khoản hệ thống
public class LoginActivity extends AppCompatActivity {

    // Khai báo View giao diện và Firebase Auth
    private TextInputEditText edtEmail, edtPassword;
    private MaterialButton btnLogin;
    private TextView tvForgotPassword;
    private ProgressBar progressBar;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Khởi tạo Firebase Auth
        mAuth = FirebaseAuth.getInstance();

        // Ánh xạ View giao diện
        edtEmail = findViewById(R.id.edtEmail);
        edtPassword = findViewById(R.id.edtPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvForgotPassword = findViewById(R.id.tvForgotPassword);
        progressBar = findViewById(R.id.progressBar);

        // Sự kiện nút bấm
        btnLogin.setOnClickListener(v -> handleLogin());
        tvForgotPassword.setOnClickListener(v -> showForgotPasswordDialog());
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Kiểm tra nếu đã đăng nhập thì điều hướng trực tiếp
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            setLoading(true);
            AuthHelper.fetchUserAndRoute(this, currentUser.getUid(), this::onAuthError);
        }
    }

    // Xử lý đăng nhập bằng email và mật khẩu
    private void handleLogin() {
        String email = edtEmail.getText() != null ? edtEmail.getText().toString().trim() : "";
        String password = edtPassword.getText() != null ? edtPassword.getText().toString().trim() : "";

        if (TextUtils.isEmpty(email) || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            edtEmail.setError("Email không hợp lệ");
            return;
        }
        if (password.length() < 6) {
            edtPassword.setError("Mật khẩu tối thiểu 6 ký tự");
            return;
        }

        setLoading(true);
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    if (result.getUser() != null) {
                        AuthHelper.fetchUserAndRoute(this, result.getUser().getUid(), this::onAuthError);
                    }
                })
                .addOnFailureListener(e -> onAuthError("Sai email hoặc mật khẩu."));
    }

    // Hiển thị hộp thoại quên mật khẩu
    private void showForgotPasswordDialog() {
        String currentEmail = edtEmail.getText() != null ? edtEmail.getText().toString().trim() : "";

        DialogHelper.showInputDialog(
                this,
                "Khôi phục mật khẩu",
                "Hệ thống sẽ gửi liên kết đặt lại mật khẩu qua email của bạn.",
                "Nhập email trường cấp",
                currentEmail,
                InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                this::sendResetEmail
        );
    }

    // Gửi email khôi phục mật khẩu
    private void sendResetEmail(String email) {
        if (TextUtils.isEmpty(email) || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Vui lòng nhập email hợp lệ", Toast.LENGTH_SHORT).show();
            return;
        }
        setLoading(true);
        mAuth.sendPasswordResetEmail(email)
                .addOnSuccessListener(unused -> {
                    setLoading(false);
                    Toast.makeText(this, "Đã gửi email khôi phục. Hãy kiểm tra hộp thư!", Toast.LENGTH_LONG).show();
                })
                .addOnFailureListener(e -> onAuthError("Không thể gửi email: " + e.getMessage()));
    }

    // Xử lý lỗi đăng nhập/xác thực
    private void onAuthError(String message) {
        setLoading(false);
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    // Trạng thái tải dữ liệu
    private void setLoading(boolean isLoading) {
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        btnLogin.setEnabled(!isLoading);
    }
}
