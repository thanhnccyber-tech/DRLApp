package com.example.drlapp.ui.common;

import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.drlapp.R;
import com.example.drlapp.models.User;
import com.example.drlapp.utils.AuthHelper;
import com.example.drlapp.utils.CloudinaryHelper;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.DialogHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class ProfileActivity extends AppCompatActivity {

    private ShapeableImageView imgAvatar;
    private TextView tvFullName, tvStudentId, tvEmail, tvClassFaculty, tvRole;
    private ProgressBar progressBar;

    private FirebaseUser currentUser;
    private FirebaseFirestore db;

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::uploadAvatar);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            AuthHelper.logout(this);
            return;
        }
        db = FirebaseFirestore.getInstance();

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        imgAvatar = findViewById(R.id.imgAvatar);
        tvFullName = findViewById(R.id.tvFullName);
        tvStudentId = findViewById(R.id.tvStudentId);
        tvEmail = findViewById(R.id.tvEmail);
        tvClassFaculty = findViewById(R.id.tvClassFaculty);
        tvRole = findViewById(R.id.tvRole);
        progressBar = findViewById(R.id.progressBar);

        View.OnClickListener pickAction = v -> pickImageLauncher.launch("image/*");
        imgAvatar.setOnClickListener(pickAction);
        findViewById(R.id.tvChangeAvatar).setOnClickListener(pickAction);

        findViewById(R.id.btnChangePassword).setOnClickListener(v -> showChangePasswordDialog());
        findViewById(R.id.btnLogout).setOnClickListener(v -> AuthHelper.logout(this));

        loadUserProfile();
    }

    private void loadUserProfile() {
        setLoading(true);
        db.collection(Constants.COL_USERS).document(currentUser.getUid())
                .get()
                .addOnSuccessListener(doc -> {
                    setLoading(false);
                    User user = doc.toObject(User.class);
                    if (user == null) return;

                    tvFullName.setText(user.getFullName() != null ? user.getFullName() : "--");
                    tvStudentId.setText("Mã số: " + safeText(user.getStudentId()));
                    tvEmail.setText("Email: " + safeText(user.getEmail()));
                    tvClassFaculty.setText("Lớp / Khoa: " + safeText(user.getClassName())
                            + " - " + safeText(user.getFaculty())
                            + (user.getCohort() != null ? " (" + user.getCohort() + ")" : ""));
                    tvRole.setText("Vai trò: " + safeText(user.getRole()));

                    if (user.getAvatarUrl() != null && !user.getAvatarUrl().isEmpty()) {
                        Glide.with(this).load(user.getAvatarUrl()).into(imgAvatar);
                    }
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(this, "Lỗi tải hồ sơ: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void uploadAvatar(Uri uri) {
        if (uri == null) return;
        setLoading(true);
        CloudinaryHelper.uploadImage(this, uri, new CloudinaryHelper.UploadCallback() {
            @Override
            public void onSuccess(String imageUrl) {
                db.collection(Constants.COL_USERS).document(currentUser.getUid())
                        .update("avatarUrl", imageUrl)
                        .addOnSuccessListener(unused -> {
                            setLoading(false);
                            Glide.with(ProfileActivity.this).load(imageUrl).into(imgAvatar);
                            Toast.makeText(ProfileActivity.this, "Cập nhật ảnh đại diện thành công", Toast.LENGTH_SHORT).show();
                        })
                        .addOnFailureListener(e -> {
                            setLoading(false);
                            Toast.makeText(ProfileActivity.this, "Lỗi lưu URL ảnh", Toast.LENGTH_SHORT).show();
                        });
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                Toast.makeText(ProfileActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showChangePasswordDialog() {
        DialogHelper.showInputDialog(
                this,
                "Đổi mật khẩu",
                "Nhập mật khẩu mới (tối thiểu 6 ký tự).",
                "Mật khẩu mới",
                null,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD,
                newPassword -> {
                    if (newPassword.length() < 6) {
                        Toast.makeText(this, "Mật khẩu phải có ít nhất 6 ký tự", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    setLoading(true);
                    currentUser.updatePassword(newPassword)
                            .addOnSuccessListener(unused -> {
                                setLoading(false);
                                Toast.makeText(this, "Đổi mật khẩu thành công!", Toast.LENGTH_SHORT).show();
                            })
                            .addOnFailureListener(e -> {
                                setLoading(false);
                                Toast.makeText(this, "Vui lòng đăng xuất và đăng nhập lại trước khi đổi mật khẩu.", Toast.LENGTH_LONG).show();
                            });
                }
        );
    }

    private String safeText(String val) {
        return (val == null || val.isEmpty()) ? "--" : val;
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}