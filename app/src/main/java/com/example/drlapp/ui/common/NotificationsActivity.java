package com.example.drlapp.ui.common;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.models.AppNotification;
import com.example.drlapp.utils.Constants;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.List;

// Màn hình Trung tâm thông báo hệ thống
public class NotificationsActivity extends AppCompatActivity {

    // Khai báo View giao diện
    private TextView tvEmpty;
    private ProgressBar progressBar;

    // Khai báo danh sách và Adapter thông báo
    private final List<AppNotification> items = new ArrayList<>();
    private NotificationAdapter adapter;
    private FirebaseFirestore db;
    private ListenerRegistration listener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);

        // Khởi tạo Firebase
        db = FirebaseFirestore.getInstance();

        // Cấu hình Toolbar
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        // Ánh xạ View
        tvEmpty = findViewById(R.id.tvEmpty);
        progressBar = findViewById(R.id.progressBar);

        // Cấu hình RecyclerView
        RecyclerView rv = findViewById(R.id.rvNotifications);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NotificationAdapter(items, this::markAsRead);
        rv.setAdapter(adapter);

        // Sự kiện đánh dấu đã đọc tất cả
        findViewById(R.id.btnMarkAllRead).setOnClickListener(v -> markAllAsRead());

        // Lắng nghe danh sách thông báo
        listenNotifications();
    }

    // Lắng nghe danh sách thông báo cá nhân từ Firestore
    private void listenNotifications() {
        String uid = FirebaseAuth.getInstance().getUid();
        if (TextUtils.isEmpty(uid)) {
            progressBar.setVisibility(View.GONE);
            tvEmpty.setVisibility(View.VISIBLE);
            return;
        }

        listener = db.collection(Constants.COL_NOTIFICATIONS)
                .whereEqualTo("userUid", uid)
                .addSnapshotListener((snapshots, e) -> {
                    progressBar.setVisibility(View.GONE);
                    if (e != null || snapshots == null) {
                        Toast.makeText(this, "Lỗi tải thông báo", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    items.clear();
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        AppNotification n = doc.toObject(AppNotification.class);
                        if (n != null) {
                            n.setId(doc.getId());
                            items.add(n);
                        }
                    }
                    items.sort((a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
                    adapter.notifyDataSetChanged();
                    tvEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
                });
    }

    // Đánh dấu 1 thông báo là đã đọc
    private void markAsRead(AppNotification item) {
        if (item.isRead() || TextUtils.isEmpty(item.getId())) return;
        db.collection(Constants.COL_NOTIFICATIONS)
                .document(item.getId())
                .update("read", true);
    }

    // Đánh dấu tất cả thông báo là đã đọc bằng WriteBatch
    private void markAllAsRead() {
        WriteBatch batch = db.batch();
        boolean hasUnread = false;
        for (AppNotification n : items) {
            if (!n.isRead() && !TextUtils.isEmpty(n.getId())) {
                batch.update(db.collection(Constants.COL_NOTIFICATIONS).document(n.getId()), "read", true);
                hasUnread = true;
            }
        }
        if (!hasUnread) return;
        batch.commit()
                .addOnSuccessListener(unused ->
                        Toast.makeText(this, "Đã đánh dấu tất cả là đã đọc", Toast.LENGTH_SHORT).show());
    }

    // Hủy listener khi Activity bị hủy
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (listener != null) listener.remove();
    }
}
