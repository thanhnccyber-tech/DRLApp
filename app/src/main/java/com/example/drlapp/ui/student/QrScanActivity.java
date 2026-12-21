package com.example.drlapp.ui.student;

import android.Manifest;
import android.content.pm.PackageManager;
import android.media.Image;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.OptIn;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ExperimentalGetImage;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.example.drlapp.R;
import com.example.drlapp.models.Event;
import com.example.drlapp.models.Semester;
import com.example.drlapp.models.User;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.DialogHelper;
import com.example.drlapp.utils.ScoreHelper;
import com.example.drlapp.utils.StudentEventService;
import com.example.drlapp.utils.UserSession;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.mlkit.vision.barcode.BarcodeScanner;
import com.google.mlkit.vision.barcode.BarcodeScannerOptions;
import com.google.mlkit.vision.barcode.BarcodeScanning;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.common.InputImage;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

// Màn hình quét mã QR động bằng CameraX và ML Kit
public class QrScanActivity extends AppCompatActivity {

    // Khai báo Hằng số Intent Extra
    public static final String EXTRA_EVENT_ID = "extra_event_id";

    // Khai báo View giao diện
    private PreviewView previewView;
    private TextView tvEventTitle, tvEventSub, tvStatus, tvCameraHint;
    private ProgressBar progressBar;

    // Khai báo biến dữ liệu
    private String expectedEventId;
    private User user;

    // Khai báo CameraX & Barcode Scanner
    private ExecutorService analysisExecutor;
    private BarcodeScanner scanner;
    private final AtomicBoolean scanning = new AtomicBoolean(false);
    private final Handler handler = new Handler(Looper.getMainLooper());

    // Quyền truy cập Camera
    private final ActivityResultLauncher<String> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    startCamera();
                } else {
                    showCameraDenied();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_qr_scan);

        expectedEventId = getIntent().getStringExtra(EXTRA_EVENT_ID);

        // Cấu hình Toolbar
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        // Ánh xạ View giao diện
        previewView = findViewById(R.id.previewView);
        tvEventTitle = findViewById(R.id.tvEventTitle);
        tvEventSub = findViewById(R.id.tvEventSub);
        tvStatus = findViewById(R.id.tvStatus);
        tvCameraHint = findViewById(R.id.tvCameraHint);
        progressBar = findViewById(R.id.progressBar);

        // Nút dán mã QR thủ công
        findViewById(R.id.btnManual).setOnClickListener(v -> showManualDialog());

        // Khởi tạo Barcode Scanner
        analysisExecutor = Executors.newSingleThreadExecutor();
        scanner = BarcodeScanning.getClient(new BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build());

        // Tải thông tin sự kiện & người dùng
        loadEventInfo();
        UserSession.load(new UserSession.Callback() {
            @Override
            public void onLoaded(User u) {
                user = u;
                scanning.set(true);
            }

            @Override
            public void onError(String message) {
                setStatus(message, true);
            }
        });

        // Kiểm tra quyền camera
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    // Tải thông tin sự kiện
    private void loadEventInfo() {
        if (expectedEventId == null) return;
        FirebaseFirestore.getInstance().collection(Constants.COL_EVENTS).document(expectedEventId).get()
                .addOnSuccessListener(doc -> {
                    Event e = doc.toObject(Event.class);
                    if (e == null) return;
                    tvEventTitle.setText(e.getTitle());
                    tvEventSub.setText(e.getLocation() + " · +" + e.getPoints() + " " + e.getPointType());
                });
    }

    // Khởi tạo CameraX

    // Bắt đầu Camera
    private void startCamera() {
        tvCameraHint.setText("Đưa mã QR vào khung");
        ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(this);
        future.addListener(() -> {
            try {
                bindUseCases(future.get());
            } catch (Exception e) {
                setStatus("Không mở được camera: " + e.getMessage(), true);
            }
        }, ContextCompat.getMainExecutor(this));
    }

    // Liên kết camera vào vòng đời ứng dụng
    private void bindUseCases(ProcessCameraProvider provider) {
        Preview preview = new Preview.Builder().build();
        preview.setSurfaceProvider(previewView.getSurfaceProvider());

        ImageAnalysis analysis = new ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build();
        analysis.setAnalyzer(analysisExecutor, this::analyze);

        provider.unbindAll();
        provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis);
    }

    // Phân tích khung hình camera bằng ML Kit Barcode
    @OptIn(markerClass = ExperimentalGetImage.class)
    private void analyze(ImageProxy proxy) {
        Image media = proxy.getImage();
        if (media == null || !scanning.get()) {
            proxy.close();
            return;
        }
        InputImage image = InputImage.fromMediaImage(media, proxy.getImageInfo().getRotationDegrees());
        scanner.process(image)
                .addOnSuccessListener(codes -> {
                    for (Barcode code : codes) {
                        String raw = code.getRawValue();
                        if (raw != null && scanning.compareAndSet(true, false)) {
                            handlePayload(raw);
                            break;
                        }
                    }
                })
                .addOnCompleteListener(task -> proxy.close());
    }

    // Thông báo từ chối quyền camera
    private void showCameraDenied() {
        tvCameraHint.setText("Chưa cấp quyền camera");
        setStatus("Bạn cần cấp quyền camera để quét QR. Hoặc dùng \"Nhập mã thủ công\".", true);
    }

    // Xử lý mã QR

    // Hộp thoại nhập chuỗi QR thủ công
    private void showManualDialog() {
        DialogHelper.showInputDialog(
                this,
                "Nhập mã thủ công",
                "Dán nội dung mã QR (dạng DRL|...|...|...) mà ban tổ chức cung cấp.",
                "Nội dung mã QR",
                null,
                InputType.TYPE_CLASS_TEXT,
                text -> {
                    if (text.isEmpty()) return;
                    if (scanning.compareAndSet(true, false)) {
                        handlePayload(text);
                    }
                });
    }

    // Xử lý chuỗi mã QR quét được và thực hiện điểm danh
    private void handlePayload(String raw) {
        if (user == null) {
            setStatus("Đang tải hồ sơ, vui lòng thử lại.", true);
            resumeScanningLater();
            return;
        }
        progressBar.setVisibility(View.VISIBLE);
        setStatus("Đang xác thực mã QR...", false);

        StudentEventService.attendByQr(user, raw, expectedEventId, new StudentEventService.AttendCallback() {
            @Override
            public void onSuccess(StudentEventService.AttendResult result) {
                progressBar.setVisibility(View.INVISIBLE);
                refreshScoreInBackground(result);
                new MaterialAlertDialogBuilder(QrScanActivity.this)
                        .setTitle("Điểm danh thành công")
                        .setMessage(result.eventTitle + "\n\nBạn được ghi nhận +" + result.points + " điểm "
                                + (Constants.POINT_TYPE_DRL.equals(result.pointType) ? "rèn luyện" : "công tác xã hội") + ".")
                        .setCancelable(false)
                        .setPositiveButton("Xong", (d, w) -> finish())
                        .show();
            }

            @Override
            public void onFailure(String message) {
                progressBar.setVisibility(View.INVISIBLE);
                setStatus(message, true);
                resumeScanningLater();
            }
        });
    }

    // Cập nhật điểm chạy ngầm
    private void refreshScoreInBackground(StudentEventService.AttendResult result) {
        if (result.semesterId == null) return;
        Semester s = new Semester();
        s.setId(result.semesterId);
        ScoreHelper.loadAndSync(user, s, new ScoreHelper.Callback() {
            @Override public void onResult(ScoreHelper.Result r) {}
            @Override public void onError(String message) {}
        });
    }

    // Khôi phục quét mã sau delay
    private void resumeScanningLater() {
        handler.postDelayed(() -> scanning.set(true), 2500);
    }

    // Cập nhật nhãn trạng thái
    private void setStatus(String message, boolean error) {
        tvStatus.setText(message);
        tvStatus.setTextColor(ContextCompat.getColor(this, error ? R.color.red_err : R.color.text_secondary));
    }

    // Giải phóng tài nguyên khi Activity bị hủy
    @Override
    protected void onDestroy() {
        super.onDestroy();
        scanning.set(false);
        handler.removeCallbacksAndMessages(null);
        if (scanner != null) scanner.close();
        if (analysisExecutor != null) analysisExecutor.shutdown();
    }
}
