package com.example.drlapp.ui.student;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.drlapp.R;
import com.example.drlapp.models.Event;
import com.example.drlapp.models.EventRegistration;
import com.example.drlapp.models.User;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.DateTimeUtils;
import com.example.drlapp.utils.EventHelper;
import com.example.drlapp.utils.StudentEventHelper;
import com.example.drlapp.utils.StudentEventService;
import com.example.drlapp.utils.UiHelper;
import com.example.drlapp.utils.UserSession;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

// Màn hình chi tiết sự kiện cho Sinh viên (Đăng ký / Hủy đăng ký / Quét QR)
public class StudentEventDetailActivity extends AppCompatActivity {

    // Khai báo Hằng số Intent Extra
    public static final String EXTRA_EVENT_ID = "extra_event_id";

    // Khai báo View giao diện
    private TextView tvTitle, tvPointBadge, tvStatusBadge, tvDescription, tvTime, tvLocation,
            tvRegTime, tvSlots, tvPoints, tvMyStatus;
    private MaterialButton btnPrimary, btnScan;

    // Khai báo biến dữ liệu
    private String eventId;
    private Event currentEvent;
    private String regStatus;
    private boolean busy = false;
    private ListenerRegistration eventListener, regListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_event_detail);

        // Lấy Intent Extra
        eventId = getIntent().getStringExtra(EXTRA_EVENT_ID);
        String uid = FirebaseAuth.getInstance().getUid();
        if (eventId == null || uid == null) {
            finish();
            return;
        }

        // Cấu hình Toolbar
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        // Ánh xạ View
        tvTitle = findViewById(R.id.tvTitle);
        tvPointBadge = findViewById(R.id.tvPointBadge);
        tvStatusBadge = findViewById(R.id.tvStatusBadge);
        tvDescription = findViewById(R.id.tvDescription);
        tvTime = findViewById(R.id.tvTime);
        tvLocation = findViewById(R.id.tvLocation);
        tvRegTime = findViewById(R.id.tvRegTime);
        tvSlots = findViewById(R.id.tvSlots);
        tvPoints = findViewById(R.id.tvPoints);
        tvMyStatus = findViewById(R.id.tvMyStatus);
        btnPrimary = findViewById(R.id.btnPrimary);
        btnScan = findViewById(R.id.btnScan);

        // Sự kiện các nút bấm
        btnPrimary.setOnClickListener(v -> onPrimaryClick());
        btnScan.setOnClickListener(v -> {
            Intent intent = new Intent(this, QrScanActivity.class);
            intent.putExtra(QrScanActivity.EXTRA_EVENT_ID, eventId);
            startActivity(intent);
        });

        // Lắng nghe dữ liệu sự kiện và lượt đăng ký của sinh viên
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        eventListener = db.collection(Constants.COL_EVENTS).document(eventId)
                .addSnapshotListener((doc, e) -> {
                    if (e != null || doc == null || !doc.exists()) return;
                    currentEvent = doc.toObject(Event.class);
                    if (currentEvent != null) {
                        currentEvent.setId(doc.getId());
                        render();
                    }
                });
        regListener = db.collection(Constants.COL_REGISTRATIONS)
                .document(StudentEventService.registrationId(eventId, uid))
                .addSnapshotListener((doc, e) -> {
                    if (e != null || doc == null) return;
                    EventRegistration reg = doc.exists() ? doc.toObject(EventRegistration.class) : null;
                    regStatus = reg != null ? reg.getStatus() : null;
                    render();
                });
    }

    // Hiển thị thông tin sự kiện và trạng thái thao tác
    private void render() {
        if (currentEvent == null) return;
        Event e = currentEvent;
        long now = System.currentTimeMillis();
        boolean isDrl = Constants.POINT_TYPE_DRL.equals(e.getPointType());

        tvTitle.setText(e.getTitle());
        tvDescription.setText(e.getDescription() != null && !e.getDescription().isEmpty()
                ? e.getDescription() : "Không có mô tả.");
        tvTime.setText(DateTimeUtils.formatTimeRange(e.getStartTime(), e.getEndTime()));
        tvLocation.setText(e.getLocation());
        tvRegTime.setText(DateTimeUtils.formatTimeRange(e.getRegistrationStartTime(), e.getRegistrationEndTime()));
        tvSlots.setText(e.getRegisteredCount() + " / " + e.getMaxParticipants() + " đã đăng ký");
        tvPoints.setText("+" + e.getPoints() + " điểm " + (isDrl ? "rèn luyện" : "công tác xã hội")
                + (isDrl && e.getCriterionName() != null ? " (" + e.getCriterionName() + ")" : ""));

        tvPointBadge.setText(StudentEventHelper.pointBadge(e));
        UiHelper.pill(tvPointBadge, isDrl ? UiHelper.PILL_GREEN : UiHelper.PILL_ORANGE);

        int left = Math.max(0, e.getMaxParticipants() - e.getRegisteredCount());
        if (StudentEventHelper.isFull(e)) {
            tvStatusBadge.setText("Hết chỗ");
            UiHelper.pill(tvStatusBadge, UiHelper.PILL_RED);
        } else {
            tvStatusBadge.setText("Còn " + left + " chỗ");
            UiHelper.pill(tvStatusBadge, UiHelper.PILL_GREEN);
        }

        StudentEventHelper.Action action = StudentEventHelper.resolve(e, regStatus, now);
        if (action.canCancel) {
            btnPrimary.setText("Hủy đăng ký");
            btnPrimary.setEnabled(!busy);
        } else if (action.canRegister) {
            btnPrimary.setText("Đăng ký tham gia");
            btnPrimary.setEnabled(!busy);
        } else {
            btnPrimary.setText(action.label);
            btnPrimary.setEnabled(false);
        }
        btnScan.setVisibility(action.canScan ? View.VISIBLE : View.GONE);

        if (Constants.REG_STATUS_ATTENDED.equals(regStatus)) {
            tvMyStatus.setText("Bạn đã điểm danh sự kiện này.");
        } else if (Constants.REG_STATUS_REGISTERED.equals(regStatus)) {
            tvMyStatus.setText(action.canScan
                    ? "Đã đến giờ điểm danh — bấm \"Quét QR\" để ghi nhận tham gia."
                    : "Bạn đã đăng ký. " + EventHelper.getQrUnavailableReason(e, now));
        } else {
            tvMyStatus.setText("");
        }
    }

    // Xử lý sự kiện bấm nút Đăng ký / Hủy đăng ký
    private void onPrimaryClick() {
        if (currentEvent == null || busy) return;
        StudentEventHelper.Action action = StudentEventHelper.resolve(currentEvent, regStatus, System.currentTimeMillis());
        if (action.canCancel) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Hủy đăng ký")
                    .setMessage("Bạn chắc chắn muốn hủy đăng ký sự kiện \"" + currentEvent.getTitle() + "\"?")
                    .setPositiveButton("Hủy đăng ký", (d, w) -> runAction(false))
                    .setNegativeButton("Đóng", null)
                    .show();
        } else if (action.canRegister) {
            runAction(true);
        }
    }

    // Thực thi thao tác Đăng ký hoặc Hủy đăng ký bằng Transaction
    private void runAction(boolean register) {
        setBusy(true);
        UserSession.load(new UserSession.Callback() {
            @Override
            public void onLoaded(User user) {
                StudentEventService.Callback cb = new StudentEventService.Callback() {
                    @Override
                    public void onSuccess() {
                        setBusy(false);
                        Toast.makeText(StudentEventDetailActivity.this,
                                register ? "Đăng ký thành công!" : "Đã hủy đăng ký.", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onFailure(String message) {
                        setBusy(false);
                        Toast.makeText(StudentEventDetailActivity.this, message, Toast.LENGTH_LONG).show();
                    }
                };
                if (register) StudentEventService.register(user, eventId, cb);
                else StudentEventService.cancel(user, eventId, cb);
            }

            @Override
            public void onError(String message) {
                setBusy(false);
                Toast.makeText(StudentEventDetailActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    // Trạng thái xử lý
    private void setBusy(boolean b) {
        busy = b;
        render();
    }

    // Hủy listener khi Activity bị hủy
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (eventListener != null) eventListener.remove();
        if (regListener != null) regListener.remove();
    }
}
