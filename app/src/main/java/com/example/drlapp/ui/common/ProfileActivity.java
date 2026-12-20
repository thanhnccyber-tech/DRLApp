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

/** Hồ sơ cá nhân dùng chung; chế độ sinh viên hiển thị thêm thanh điều hướng dưới. */
public class ProfileActivity extends AppCompatActivity {

    private static final String PREFS_PROFILE = "profile_preferences";
    private static final String KEY_DARK_MODE = "dark_mode";
    private static final String KEY_HIDE_RANK = "hide_rank";

    private ShapeableImageView imgAvatar;
    private TextView tvFullName, tvStudentId, tvAvatarInitial;
    private TextView tvProfileDrl, tvProfileCtxh, tvProfileEvents;
    private ProgressBar progressBar;
    private SwitchMaterial switchDarkMode;

    private FirebaseUser currentUser;
    private FirebaseFirestore db;
    private SharedPreferences preferences;

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::uploadAvatar);

    private final ActivityResultLauncher<Intent> personalInfoLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) loadUserProfile();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        preferences = getSharedPreferences(PREFS_PROFILE, MODE_PRIVATE);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            AuthHelper.logout(this);
            return;
        }
        db = FirebaseFirestore.getInstance();

        imgAvatar = findViewById(R.id.imgAvatar);
        tvAvatarInitial = findViewById(R.id.tvAvatarInitial);
        tvFullName = findViewById(R.id.tvFullName);
        tvStudentId = findViewById(R.id.tvStudentId);
        tvProfileDrl = findViewById(R.id.tvProfileDrl);
        tvProfileCtxh = findViewById(R.id.tvProfileCtxh);
        tvProfileEvents = findViewById(R.id.tvProfileEvents);
        progressBar = findViewById(R.id.progressBar);
        switchDarkMode = findViewById(R.id.switchDarkMode);

        setupNavigation();
        setupProfileActions();
        setupDarkModeSwitch();

        loadUserProfile();
        loadProfileStats();
    }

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

    private void setupDarkModeSwitch() {
        switchDarkMode.setChecked(preferences.getBoolean(KEY_DARK_MODE, false));
        switchDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
            preferences.edit().putBoolean(KEY_DARK_MODE, isChecked).apply();
            AppCompatDelegate.setDefaultNightMode(isChecked
                    ? AppCompatDelegate.MODE_NIGHT_YES
                    : AppCompatDelegate.MODE_NIGHT_NO);
        });
    }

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

                    if (isStudentRole(user.getRole())) {
                        View.OnClickListener noEditAction = v ->
                                Toast.makeText(this, "Thông tin cá nhân của sinh viên không được phép chỉnh sửa.", Toast.LENGTH_SHORT).show();
                        imgAvatar.setOnClickListener(noEditAction);
                        tvAvatarInitial.setOnClickListener(noEditAction);
                    }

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

    /** Đồng bộ 3 số liệu trên thẻ đầu trang với dữ liệu học kỳ và điểm danh thực tế. */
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
                        // Giữ số 0 mặc định nếu chưa có dữ liệu điểm.
                    }
                });
            }

            @Override
            public void onError(String message) {
                // Vẫn tiếp tục tải số sự kiện đã tham gia ở bên dưới.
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

    private void showLanguageDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Ngôn ngữ")
                .setMessage("Ngôn ngữ hiện tại: Tiếng Việt")
                .setPositiveButton("Đóng", null)
                .show();
    }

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

    private String safeText(String value) {
        return (value == null || value.trim().isEmpty()) ? "--" : value.trim();
    }

    private boolean isStudentRole(String role) {
        if (android.text.TextUtils.isEmpty(role)) return true;
        String normalized = role.trim().toLowerCase(java.util.Locale.ROOT);
        return normalized.equals("student") || normalized.equals("sv") || normalized.equals("sinh viên");
    }

    private String initialOf(String name) {
        if (name == null || name.trim().isEmpty() || "--".equals(name)) return "SV";
        return name.trim().substring(0, 1).toUpperCase(java.util.Locale.getDefault());
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
