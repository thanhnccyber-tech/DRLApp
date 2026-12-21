package com.example.drlapp.ui.student;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.example.drlapp.R;
import com.example.drlapp.ui.common.ProfileActivity;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.example.drlapp.utils.NotificationHelper;

// Màn hình chính khung điều hướng của phân hệ Sinh viên
public class StudentMainActivity extends AppCompatActivity {

    // Khai báo Hằng số Intent Extra
    public static final String EXTRA_OPEN_TAB = "open_student_tab";
    public static final String EXTRA_STUDENT_MODE = "student_profile_mode";

    // Khai báo View giao diện
    private MaterialToolbar toolbar;
    private BottomNavigationView bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_main);

        // Đồng bộ token FCM cho thông báo
        NotificationHelper.syncFcmToken();

        // Ánh xạ View giao diện
        toolbar = findViewById(R.id.toolbar);
        bottomNav = findViewById(R.id.bottomNav);

        // Cấu hình nút Back trên Toolbar
        toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
        toolbar.setNavigationOnClickListener(v -> bottomNav.setSelectedItemId(R.id.nav_home));

        // Thiết lập sự kiện chọn tab ở Thanh điều hướng dưới (BottomNavigationView)
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_profile) {
                Intent profile = new Intent(this, ProfileActivity.class);
                profile.putExtra(EXTRA_STUDENT_MODE, true);
                startActivity(profile);
                return false;
            }
            show(id);
            return true;
        });

        // Chọn Tab mặc định từ Intent
        int startTab = getIntent().getIntExtra(EXTRA_OPEN_TAB, R.id.nav_home);
        if (savedInstanceState == null) {
            bottomNav.setSelectedItemId(startTab);
        } else {
            updateToolbar(bottomNav.getSelectedItemId());
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        int tab = intent.getIntExtra(EXTRA_OPEN_TAB, R.id.nav_home);
        bottomNav.setSelectedItemId(tab);
    }

    // Mở chuyển trực tiếp sang Tab Sự kiện
    public void openEventsTab() {
        bottomNav.setSelectedItemId(R.id.nav_events);
    }

    // Chuyển đổi Fragment hiển thị tương ứng với Tab chọn
    private void show(int itemId) {
        Fragment fragment;
        if (itemId == R.id.nav_events) {
            fragment = new StudentEventsFragment();
        } else if (itemId == R.id.nav_scores) {
            fragment = new StudentScoreFragment();
        } else {
            fragment = new StudentHomeFragment();
        }
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
        updateToolbar(itemId);
    }

    // Cập nhật giao diện Toolbar theo Tab chọn
    private void updateToolbar(int itemId) {
        if (itemId == R.id.nav_home) {
            toolbar.setVisibility(View.GONE);
            return;
        }
        toolbar.setVisibility(View.VISIBLE);
        if (itemId == R.id.nav_events) toolbar.setTitle("Sự kiện");
        else if (itemId == R.id.nav_scores) toolbar.setTitle("Điểm rèn luyện");
    }
}
