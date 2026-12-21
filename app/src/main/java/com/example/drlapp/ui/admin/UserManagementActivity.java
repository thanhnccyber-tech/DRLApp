package com.example.drlapp.ui.admin;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.models.User;
import com.example.drlapp.utils.Constants;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// Màn hình Quản lý tài khoản người dùng
public class UserManagementActivity extends AppCompatActivity {

    private static final String SECONDARY_APP_NAME = "SecondaryAdminApp";

    // Khai báo View giao diện
    private TextInputEditText edtSearch;
    private ChipGroup chipGroupRole;
    private TextView tvEmpty;
    private ProgressBar progressBar;

    // Khai báo danh sách và Adapter tài khoản
    private final List<User> allUsers = new ArrayList<>();
    private final List<User> shownUsers = new ArrayList<>();
    private UserAdapter adapter;

    // Khai báo kết nối Firestore
    private FirebaseFirestore db;
    private ListenerRegistration userListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_management);

        // Khởi tạo Firebase
        db = FirebaseFirestore.getInstance();

        // Cấu hình Toolbar
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        // Ánh xạ View giao diện
        edtSearch = findViewById(R.id.edtSearch);
        chipGroupRole = findViewById(R.id.chipGroupRole);
        tvEmpty = findViewById(R.id.tvEmpty);
        progressBar = findViewById(R.id.progressBar);

        // Cấu hình RecyclerView
        RecyclerView rv = findViewById(R.id.rvUsers);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new UserAdapter(shownUsers, FirebaseAuth.getInstance().getUid(),
                new UserAdapter.OnUserActionListener() {
                    @Override
                    public void onChangeRole(User user) {
                        showChangeRoleDialog(user);
                    }

                    @Override
                    public void onToggleLock(User user) {
                        confirmToggleLock(user);
                    }
                });
        rv.setAdapter(adapter);

        // Lắng nghe sự kiện tìm kiếm và lọc vai trò
        edtSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { applyFilters(); }
        });
        chipGroupRole.setOnCheckedStateChangeListener((group, ids) -> applyFilters());

        // Sự kiện nút thêm tài khoản mới
        findViewById(R.id.fabAddUser).setOnClickListener(v -> showCreateUserDialog());

        // Tải và lắng nghe danh sách người dùng
        listenUsers();
    }

    // Lắng nghe danh sách tài khoản theo thời gian thực từ Firestore
    private void listenUsers() {
        userListener = db.collection(Constants.COL_USERS)
                .addSnapshotListener((snapshots, e) -> {
                    progressBar.setVisibility(View.GONE);
                    if (e != null || snapshots == null) {
                        toast("Lỗi tải danh sách tài khoản");
                        return;
                    }
                    allUsers.clear();
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        User u = doc.toObject(User.class);
                        if (u != null) {
                            u.setUid(doc.getId());
                            allUsers.add(u);
                        }
                    }
                    allUsers.sort((a, b) -> safe(a.getFullName()).compareToIgnoreCase(safe(b.getFullName())));
                    applyFilters();
                });
    }

    // Lọc danh sách tài khoản theo từ khóa và Chip vai trò
    private void applyFilters() {
        String keyword = edtSearch.getText() != null
                ? edtSearch.getText().toString().trim().toLowerCase(Locale.ROOT) : "";
        int checkedId = chipGroupRole.getCheckedChipId();

        shownUsers.clear();
        for (User u : allUsers) {
            if (checkedId == R.id.chipStudent && !Constants.ROLE_STUDENT.equals(u.getRole())) continue;
            if (checkedId == R.id.chipOrganizer && !Constants.ROLE_ORGANIZER.equals(u.getRole())) continue;
            if (checkedId == R.id.chipLocked && u.isActive()) continue;

            if (!keyword.isEmpty()) {
                String haystack = (safe(u.getFullName()) + " " + safe(u.getStudentId()) + " " + safe(u.getEmail()))
                        .toLowerCase(Locale.ROOT);
                if (!haystack.contains(keyword)) continue;
            }
            shownUsers.add(u);
        }
        adapter.notifyDataSetChanged();
        tvEmpty.setVisibility(shownUsers.isEmpty() ? View.VISIBLE : View.GONE);
    }

    // Hộp thoại đổi vai trò người dùng (Sinh viên <-> Ban tổ chức)
    private void showChangeRoleDialog(User user) {
        String targetRole = Constants.ROLE_STUDENT.equals(user.getRole())
                ? Constants.ROLE_ORGANIZER : Constants.ROLE_STUDENT;
        String targetLabel = Constants.ROLE_ORGANIZER.equals(targetRole) ? "Ban tổ chức" : "Sinh viên";

        new MaterialAlertDialogBuilder(this)
                .setTitle("Thay đổi vai trò")
                .setMessage("Chuyển tài khoản " + safe(user.getFullName()) + " sang vai trò " + targetLabel + "?")
                .setPositiveButton("Xác nhận", (d, w) -> db.collection(Constants.COL_USERS)
                        .document(user.getUid())
                        .update("role", targetRole)
                        .addOnSuccessListener(unused -> toast("Đã cập nhật vai trò"))
                        .addOnFailureListener(e -> toast("Lỗi: " + e.getMessage())))
                .setNegativeButton("Hủy", null)
                .show();
    }

    // Hộp thoại xác nhận khóa hoặc mở khóa tài khoản
    private void confirmToggleLock(User user) {
        boolean nextActive = !user.isActive();
        new MaterialAlertDialogBuilder(this)
                .setTitle(nextActive ? "Mở khóa tài khoản" : "Khóa tài khoản")
                .setMessage("Bạn chắc chắn muốn " + (nextActive ? "mở khóa" : "khóa")
                        + " tài khoản " + safe(user.getFullName()) + "?")
                .setPositiveButton("Xác nhận", (d, w) -> db.collection(Constants.COL_USERS)
                        .document(user.getUid())
                        .update("active", nextActive)
                        .addOnSuccessListener(unused -> toast(nextActive ? "Đã mở khóa tài khoản" : "Đã khóa tài khoản"))
                        .addOnFailureListener(e -> toast("Lỗi: " + e.getMessage())))
                .setNegativeButton("Hủy", null)
                .show();
    }

    // Hiển thị hộp thoại tạo tài khoản mới
    private void showCreateUserDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_create_user, null);
        TextInputEditText edtFullName = view.findViewById(R.id.edtFullName);
        TextInputEditText edtEmail = view.findViewById(R.id.edtEmail);
        TextInputEditText edtPassword = view.findViewById(R.id.edtPassword);
        TextInputEditText edtStudentId = view.findViewById(R.id.edtStudentId);
        RadioGroup rgRole = view.findViewById(R.id.rgRole);
        TextInputEditText edtClassName = view.findViewById(R.id.edtClassName);
        TextInputEditText edtFaculty = view.findViewById(R.id.edtFaculty);
        TextInputEditText edtCohort = view.findViewById(R.id.edtCohort);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Tạo tài khoản mới")
                .setView(view)
                .setPositiveButton("Tạo", (dialog, which) -> {
                    String fullName = textOf(edtFullName);
                    String email = textOf(edtEmail);
                    String password = textOf(edtPassword);
                    String studentId = textOf(edtStudentId);
                    String role = rgRole.getCheckedRadioButtonId() == R.id.rbOrganizer
                            ? Constants.ROLE_ORGANIZER : Constants.ROLE_STUDENT;

                    if (TextUtils.isEmpty(fullName) || TextUtils.isEmpty(studentId)) {
                        toast("Vui lòng nhập họ tên và mã số");
                        return;
                    }
                    if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                        toast("Email không hợp lệ");
                        return;
                    }
                    if (password.length() < 6) {
                        toast("Mật khẩu phải từ 6 ký tự trở lên");
                        return;
                    }

                    User newUser = new User();
                    newUser.setFullName(fullName);
                    newUser.setEmail(email);
                    newUser.setStudentId(studentId);
                    newUser.setRole(role);
                    newUser.setClassName(textOf(edtClassName));
                    newUser.setFaculty(textOf(edtFaculty));
                    newUser.setCohort(textOf(edtCohort));
                    newUser.setActive(true);

                    createUserWithSecondaryAuth(newUser, password);
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    // Tạo tài khoản trên app Firebase phụ để không làm ngắt phiên đăng nhập Admin
    private void createUserWithSecondaryAuth(User user, String password) {
        progressBar.setVisibility(View.VISIBLE);
        FirebaseApp secondaryApp;
        try {
            secondaryApp = FirebaseApp.getInstance(SECONDARY_APP_NAME);
        } catch (IllegalStateException e) {
            FirebaseOptions options = FirebaseApp.getInstance().getOptions();
            secondaryApp = FirebaseApp.initializeApp(this, options, SECONDARY_APP_NAME);
        }

        FirebaseAuth secondaryAuth = FirebaseAuth.getInstance(secondaryApp);
        secondaryAuth.createUserWithEmailAndPassword(user.getEmail(), password)
                .addOnSuccessListener(authResult -> {
                    if (authResult.getUser() == null) {
                        progressBar.setVisibility(View.GONE);
                        return;
                    }
                    String uid = authResult.getUser().getUid();
                    user.setUid(uid);
                    secondaryAuth.signOut();

                    db.collection(Constants.COL_USERS).document(uid).set(user)
                            .addOnSuccessListener(unused -> {
                                progressBar.setVisibility(View.GONE);
                                toast("Đã tạo tài khoản " + user.getEmail());
                            })
                            .addOnFailureListener(e -> {
                                progressBar.setVisibility(View.GONE);
                                toast("Lỗi lưu hồ sơ: " + e.getMessage());
                            });
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    toast("Không thể tạo tài khoản: " + e.getMessage());
                });
    }

    // Lấy chuỗi chữ cắt khoảng trắng
    private String textOf(TextInputEditText edt) {
        return edt.getText() != null ? edt.getText().toString().trim() : "";
    }

    // Chuỗi an toàn
    private String safe(String s) {
        return s != null ? s : "";
    }

    // Hiển thị Toast
    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    // Hủy listener khi Activity bị hủy
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (userListener != null) userListener.remove();
    }
}
