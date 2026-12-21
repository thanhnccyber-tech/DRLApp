package com.example.drlapp.ui.organizer;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.InputType;
import android.text.TextUtils;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.models.Event;
import com.example.drlapp.models.EventRegistration;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.DialogHelper;
import com.example.drlapp.utils.EventHelper;
import com.example.drlapp.utils.QrCodeHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

// Màn hình điểm danh sự kiện bằng mã QR động hoặc thủ công
public class EventAttendanceActivity extends AppCompatActivity {

    // Khai báo Hằng số Intent Extra
    public static final String EXTRA_EVENT_ID = "extra_event_id";

    // Khai báo các View giao diện
    private TextView tvEventTitle, tvQrCountdown, tvAttendedCount;
    private ImageView imgQrCode;

    // Khai báo danh sách và Adapter điểm danh
    private final List<EventRegistration> attendedList = new ArrayList<>();
    private RegistrationAdapter adapter;

    // Khai báo Firestore và biến quản lý QR
    private FirebaseFirestore db;
    private String eventId;
    private Event currentEvent;
    private CountDownTimer qrTimer;
    private ListenerRegistration attendedListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_event_attendance);

        // Khởi tạo Firebase
        db = FirebaseFirestore.getInstance();
        eventId = getIntent().getStringExtra(EXTRA_EVENT_ID);
        if (eventId == null) {
            finish();
            return;
        }

        // Cấu hình Toolbar
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        // Ánh xạ View giao diện
        tvEventTitle = findViewById(R.id.tvEventTitle);
        tvQrCountdown = findViewById(R.id.tvQrCountdown);
        tvAttendedCount = findViewById(R.id.tvAttendedCount);
        imgQrCode = findViewById(R.id.imgQrCode);

        // Cấu hình RecyclerView danh sách sinh viên đã điểm danh
        RecyclerView rvAttendedList = findViewById(R.id.rvAttendedList);
        rvAttendedList.setLayoutManager(new LinearLayoutManager(this));
        adapter = new RegistrationAdapter(attendedList);
        rvAttendedList.setAdapter(adapter);

        // Sự kiện điểm danh thủ công bằng MSSV
        findViewById(R.id.btnManualCheckIn).setOnClickListener(v -> showManualCheckInDialog());

        // Tải thông tin sự kiện, bắt đầu mã QR và lắng nghe danh sách điểm danh
        loadEventAndStartQr();
        listenAttendedStudents();
    }

    // Tải thông tin sự kiện và khởi tạo cơ chế QR động
    private void loadEventAndStartQr() {
        db.collection(Constants.COL_EVENTS).document(eventId).get()
                .addOnSuccessListener(doc -> {
                    currentEvent = doc.toObject(Event.class);
                    if (currentEvent == null) {
                        finish();
                        return;
                    }
                    currentEvent.setId(doc.getId());

                    String reason = EventHelper.getQrUnavailableReason(currentEvent, System.currentTimeMillis());
                    if (reason != null) {
                        Toast.makeText(this, reason, Toast.LENGTH_LONG).show();
                        finish();
                        return;
                    }

                    tvEventTitle.setText(currentEvent.getTitle());
                    startQrRotation();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Không tải được sự kiện", Toast.LENGTH_SHORT).show();
                    finish();
                });
    }

    // Bắt đầu đếm ngược và tự động đổi mã QR mỗi 30 giây
    private void startQrRotation() {
        if (!EventHelper.isQrAttendanceOpen(currentEvent, System.currentTimeMillis())) {
            Toast.makeText(this, "Đã hết thời gian điểm danh QR của sự kiện", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        refreshQrCode();
        if (qrTimer != null) qrTimer.cancel();

        qrTimer = new CountDownTimer(QrCodeHelper.QR_REFRESH_INTERVAL_MS, 1000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                if (!EventHelper.isQrAttendanceOpen(currentEvent, System.currentTimeMillis())) {
                    cancel();
                    Toast.makeText(EventAttendanceActivity.this,
                            "Sự kiện đã kết thúc, đóng mã QR điểm danh", Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                long seconds = (millisUntilFinished / 1000L) + 1;
                tvQrCountdown.setText("Tự làm mới sau: " + seconds + "s");
            }

            @Override
            public void onFinish() {
                startQrRotation();
            }
        }.start();
    }

    // Tạo lại ảnh mã QR động mới dựa trên payload bảo mật
    private void refreshQrCode() {
        if (currentEvent == null) return;
        String payload = QrCodeHelper.buildDynamicPayload(
                eventId,
                currentEvent.getQrSecret(),
                System.currentTimeMillis()
        );
        Bitmap bitmap = QrCodeHelper.generateQrBitmap(payload, 600);
        if (bitmap != null) {
            imgQrCode.setImageBitmap(bitmap);
        }
    }

    // Lắng nghe danh sách sinh viên đã điểm danh thành công
    private void listenAttendedStudents() {
        attendedListener = db.collection(Constants.COL_REGISTRATIONS)
                .whereEqualTo("eventId", eventId)
                .whereEqualTo("status", Constants.REG_STATUS_ATTENDED)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null || snapshots == null) return;
                    attendedList.clear();
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        EventRegistration reg = doc.toObject(EventRegistration.class);
                        if (reg != null) {
                            reg.setId(doc.getId());
                            attendedList.add(reg);
                        }
                    }
                    attendedList.sort((a, b) -> Long.compare(b.getAttendedAt(), a.getAttendedAt()));
                    adapter.notifyDataSetChanged();

                    int totalReg = currentEvent != null ? currentEvent.getRegisteredCount() : attendedList.size();
                    tvAttendedCount.setText("Đã điểm danh: " + attendedList.size() + " / " + totalReg + " SV");
                });
    }

    // Hiển thị hộp thoại nhập MSSV để điểm danh thủ công
    private void showManualCheckInDialog() {
        DialogHelper.showInputDialog(
                this,
                "Điểm danh thủ công",
                "Nhập MSSV của sinh viên đã đăng ký sự kiện để ghi nhận tham gia.",
                "Mã số sinh viên (MSSV)",
                null,
                InputType.TYPE_CLASS_TEXT,
                this::performManualCheckIn
        );
    }

    // Thực hiện điểm danh thủ công qua MSSV
    private void performManualCheckIn(String mssv) {
        if (TextUtils.isEmpty(mssv)) {
            Toast.makeText(this, "Vui lòng nhập MSSV", Toast.LENGTH_SHORT).show();
            return;
        }

        db.collection(Constants.COL_REGISTRATIONS)
                .whereEqualTo("eventId", eventId)
                .whereEqualTo("studentId", mssv)
                .limit(1)
                .get()
                .addOnSuccessListener(query -> {
                    if (query.isEmpty()) {
                        Toast.makeText(this, "Không tìm thấy MSSV " + mssv + " trong danh sách đăng ký", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    DocumentSnapshot doc = query.getDocuments().get(0);
                    EventRegistration reg = doc.toObject(EventRegistration.class);
                    if (reg != null && Constants.REG_STATUS_ATTENDED.equals(reg.getStatus())) {
                        Toast.makeText(this, "Sinh viên này đã điểm danh trước đó", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    doc.getReference().update(
                            "status", Constants.REG_STATUS_ATTENDED,
                            "attendedAt", System.currentTimeMillis()
                    ).addOnSuccessListener(unused -> {
                        db.collection(Constants.COL_EVENTS).document(eventId)
                                .update("attendedCount", FieldValue.increment(1));
                        Toast.makeText(this, "Điểm danh thành công: " + mssv, Toast.LENGTH_SHORT).show();
                    });
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Lỗi điểm danh: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    // Hủy bộ đếm thời gian QR và listener khi Activity bị hủy
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (qrTimer != null) qrTimer.cancel();
        if (attendedListener != null) attendedListener.remove();
    }
}
