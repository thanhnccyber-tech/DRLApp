package com.example.drlapp.ui.common;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.bumptech.glide.Glide;
import com.example.drlapp.R;
import com.example.drlapp.models.Semester;
import com.example.drlapp.models.User;
import com.example.drlapp.ui.student.StudentMainActivity;
import com.example.drlapp.utils.AuthHelper;
import com.example.drlapp.utils.CloudinaryHelper;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.ScoreHelper;
import com.example.drlapp.utils.SemesterHelper;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;

// Màn hình hồ sơ cá nhân và cài đặt ứng dụng
public class ProfileActivity extends AppCompatActivity {

    // Khai báo Hằng số SharedPreferences
    private static final String PREFS_PROFILE = "profile_preferences";
    private static final String KEY_DARK_MODE = "dark_mode";
    private static final String KEY_HIDE_RANK = "hide_rank";

    // Khai báo View giao diện
    private ShapeableImageView imgAvatar;
    private TextView tvFullName, tvStudentId, tvAvatarInitial;
    private TextView tvProfileDrl, tvProfileCtxh, tvProfileEvents;
    private ProgressBar progressBar;
    private SwitchMaterial switchDarkMode;

    // Khai báo Firebase và Preferences
    private FirebaseUser currentUser;
    private FirebaseFirestore db;
    private SharedPreferences preferences;

    // ActivityResultLauncher chọn ảnh đại diện
    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::uploadAvatar);

    // ActivityResultLauncher cập nhật thông tin cá nhân
    private final ActivityResultLauncher<Intent> personalInfoLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) loadUserProfile();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        preferences = getSharedPreferences(PREFS_PROFILE, MODE_PRIVATE);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        // Lấy người dùng hiện tại
        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            AuthHelper.logout(this);
            return;
        }
        db = FirebaseFirestore.getInstance();

        // Ánh xạ View giao diện
        imgAvatar = findViewById(R.id.imgAvatar);
        tvAvatarInitial = findViewById(R.id.tvAvatarInitial);
        tvFullName = findViewById(R.id.tvFullName);
        tvStudentId = findViewById(R.id.tvStudentId);
        tvProfileDrl = findViewById(R.id.tvProfileDrl);
        tvProfileCtxh = findViewById(R.id.tvProfileCtxh);
        tvProfileEvents = findViewById(R.id.tvProfileEvents);
        progressBar = findViewById(R.id.progressBar);
        switchDarkMode = findViewById(R.id.switchDarkMode);

        // Thiết lập thanh điều hướng và nút chức năng
        setupNavigation();
        setupProfileActions();
        setupDarkModeSwitch();

        // Tải thông tin người dùng và thống kê
        loadUserProfile();
        loadProfileStats();
    }

    // Thiết lập điều hướng tùy theo vai trò
    private void setupNavigation() {
        BottomNavigationView profileNav = findViewById(R.id.profileBottomNav);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        boolean studentMode = getIntent().getBooleanExtra(StudentMainActivity.EXTRA_STUDENT_MODE, false);

        if (studentMode) {
            toolbar.setVisibility(View.GONE);
            profileNav.setVisibility(View.VISIBLE);
            profileNav.setSelectedItemId(R.id.nav_profile);
            profileNav.setOnItemSelectedListener(item -> {
                int selected = item.getItemId();
                if (selected == R.id.nav_profile) return true;

                Intent backToStudent = new Intent(this, StudentMainActivity.class);
                backToStudent.putExtra(StudentMainActivity.EXTRA_OPEN_TAB, selected);
                backToStudent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(backToStudent);
                finish();
                return true;
            });
        } else {
            toolbar.setVisibility(View.VISIBLE);
            toolbar.setNavigationOnClickListener(v -> finish());
            profileNav.setVisibility(View.GONE);
        }
    }

    // Thiết lập hành động cho các mục trong hồ sơ
    private void setupProfileActions() {
        View.OnClickListener pickAction = v -> pickImageLauncher.launch("image/*");
        imgAvatar.setOnClickListener(pickAction);
        tvAvatarInitial.setOnClickListener(pickAction);

        findViewById(R.id.rowInfo).setOnClickListener(v ->
                personalInfoLauncher.launch(new Intent(this, PersonalInfoActivity.class)));
        findViewById(R.id.btnChangePassword).setOnClickListener(v ->
                startActivity(new Intent(this, ChangePasswordActivity.class)));
        findViewById(R.id.rowNotifications).setOnClickListener(v -> showNotificationSettingsDialog());
        findViewById(R.id.rowLanguage).setOnClickListener(v -> showLanguageDialog());
        findViewById(R.id.rowPrivacy).setOnClickListener(v -> showPrivacyDialog());
        findViewById(R.id.btnLogout).setOnClickListener(v -> AuthHelper.logout(this));
    }

    // Cấu hình công tắc chế độ tối (Dark mode)
    private void setupDarkModeSwitch() {
        switchDarkMode.setChecked(preferences.getBoolean(KEY_DARK_MODE, false));
        switchDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
            preferences.edit().putBoolean(KEY_DARK_MODE, isChecked).apply();
            AppCompatDelegate.setDefaultNightMode(isChecked
                    ? AppCompatDelegate.MODE_NIGHT_YES
                    : AppCompatDelegate.MODE_NIGHT_NO);
        });
    }

    // Tải thông tin người dùng từ Firestore
    private void loadUserProfile() {
        setLoading(true);
        db.collection(Constants.COL_USERS).document(currentUser.getUid())
                .get()
                .addOnSuccessListener(doc -> {
                    setLoading(false);
                    User user = doc.toObject(User.class);
                    if (user == null) return;

                    String fullName = user.getFullName() != null ? user.getFullName() : "--";
                    String studentId = safeText(user.getStudentId());
                    String className = safeText(user.getClassName());
                    String faculty = safeText(user.getFaculty());

                    tvFullName.setText(fullName);
                    tvAvatarInitial.setText(initialOf(fullName));
                    tvStudentId.setText("MSSV " + studentId + " · Lớp " + className + " · Khoa " + faculty);

                    if (user.getAvatarUrl() != null && !user.getAvatarUrl().isEmpty()) {
                        imgAvatar.setVisibility(View.VISIBLE);
                        tvAvatarInitial.setVisibility(View.GONE);
                        Glide.with(this).load(user.getAvatarUrl()).circleCrop().into(imgAvatar);
                    } else {
                        imgAvatar.setVisibility(View.GONE);
                        tvAvatarInitial.setVisibility(View.VISIBLE);
                    }
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(this, "Lỗi tải hồ sơ: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // Đồng bộ số liệu thống kê điểm ĐRL, CTXH và số sự kiện tham gia
    private void loadProfileStats() {
        SemesterHelper.loadAll(new SemesterHelper.Callback() {
            @Override
            public void onLoaded(List<Semester> semesters) {
                Semester semester = SemesterHelper.pickDefault(semesters);
                ScoreHelper.load(currentUser.getUid(), semester, new ScoreHelper.Callback() {
                    @Override
                    public void onResult(ScoreHelper.Result result) {
                        tvProfileDrl.setText(String.valueOf(result.drlTotal));
                        tvProfileCtxh.setText(result.ctxhTotal + "/" + Constants.CTXH_REQUIRED_POINTS);
                    }

                    @Override
                    public void onError(String message) {
                        // Giữ số 0 mặc định
                    }
                });
            }

            @Override
            public void onError(String message) {
                // Tiếp tục tải số sự kiện
            }
        });

        db.collection(Constants.COL_REGISTRATIONS)
                .whereEqualTo("studentUid", currentUser.getUid())
                .get()
                .addOnSuccessListener(snapshot -> {
                    int attendedCount = 0;
                    for (com.google.firebase.firestore.DocumentSnapshot document : snapshot.getDocuments()) {
                        if (Constants.REG_STATUS_ATTENDED.equals(document.getString("status"))) {
                            attendedCount++;
                        }
                    }
                    tvProfileEvents.setText(String.valueOf(attendedCount));
                });
    }

    // Hiển thị hộp thoại cài đặt thông báo
    private void showNotificationSettingsDialog() {
        String[] items = {"Thông báo sự kiện", "Thông báo cập nhật điểm", "Thông báo hệ thống"};
        String[] keys = {"notify_events", "notify_scores", "notify_system"};
        boolean[] checked = new boolean[keys.length];
        for (int i = 0; i < keys.length; i++) {
            checked[i] = preferences.getBoolean(keys[i], true);
        }

        new AlertDialog.Builder(this)
                .setTitle("Cài đặt thông báo")
                .setMultiChoiceItems(items, checked, (dialog, which, isChecked) -> checked[which] = isChecked)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Lưu", (dialog, which) -> {
                    SharedPreferences.Editor editor = preferences.edit();
                    for (int i = 0; i < keys.length; i++) editor.putBoolean(keys[i], checked[i]);
                    editor.apply();
                    Toast.makeText(this, "Đã lưu tùy chọn thông báo", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    // Hiển thị hộp thoại ngôn ngữ
    private void showLanguageDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Ngôn ngữ")
                .setMessage("Ngôn ngữ hiện tại: Tiếng Việt")
                .setPositiveButton("Đóng", null)
                .show();
    }

    // Hiển thị hộp thoại quyền riêng tư
    private void showPrivacyDialog() {
        boolean currentlyHidden = preferences.getBoolean(KEY_HIDE_RANK, false);
        String[] options = {"Hiển thị thứ hạng của tôi", "Ẩn thứ hạng của tôi"};
        int selected = currentlyHidden ? 1 : 0;
        new AlertDialog.Builder(this)
                .setTitle("Quyền riêng tư")
                .setSingleChoiceItems(options, selected, (dialog, which) -> {
                    boolean hideRank = which == 1;
                    preferences.edit().putBoolean(KEY_HIDE_RANK, hideRank).apply();
                    Toast.makeText(this, hideRank ? "Đã chọn ẩn thứ hạng" : "Đã chọn hiển thị thứ hạng", Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                })
                .setNegativeButton("Đóng", null)
                .show();
    }

    // Tải ảnh đại diện lên Cloudinary và cập nhật URL vào Firestore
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
                            imgAvatar.setVisibility(View.VISIBLE);
                            tvAvatarInitial.setVisibility(View.GONE);
                            Glide.with(ProfileActivity.this).load(imageUrl).circleCrop().into(imgAvatar);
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

    // Chuỗi văn bản an toàn
    private String safeText(String value) {
        return (value == null || value.trim().isEmpty()) ? "--" : value.trim();
    }

    // Chữ cái đầu tiên của tên cho Avatar dạng ký tự
    private String initialOf(String name) {
        if (name == null || name.trim().isEmpty() || "--".equals(name)) return "SV";
        return name.trim().substring(0, 1).toUpperCase(java.util.Locale.getDefault());
    }

    // Trạng thái tải dữ liệu
    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
