package com.example.drlapp.utils;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.text.TextUtils;

import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.example.drlapp.R;
import com.example.drlapp.models.AppNotification;
import com.example.drlapp.ui.common.NotificationsActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.messaging.FirebaseMessaging;

// Class bổ trợ gửi và tạo thông báo hệ thống
public final class NotificationHelper {

    public static final String CHANNEL_ID = "drl_app_notifications";
    private static final String CHANNEL_NAME = "Thông báo DRL & CTXH";

    private NotificationHelper() {}

    // Lấy FCM token hiện tại và lưu vào Firestore
    public static void syncFcmToken() {
        String uid = FirebaseAuth.getInstance().getUid();
        if (TextUtils.isEmpty(uid)) return;

        FirebaseMessaging.getInstance().getToken()
                .addOnSuccessListener(token -> saveTokenForCurrentUser(token));
    }

    // Lưu token FCM cho tài khoản đang đăng nhập
    public static void saveTokenForCurrentUser(String token) {
        String uid = FirebaseAuth.getInstance().getUid();
        if (TextUtils.isEmpty(uid) || TextUtils.isEmpty(token)) return;

        FirebaseFirestore.getInstance()
                .collection(Constants.COL_USERS)
                .document(uid)
                .update("fcmToken", token);
    }

    // Gửi 1 thông báo mới vào Firestore cho người dùng đích
    public static void sendInAppNotification(String targetUid, String title, String body, String type) {
        if (TextUtils.isEmpty(targetUid)) return;

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference ref = db.collection(Constants.COL_NOTIFICATIONS).document();
        AppNotification notif = new AppNotification(
                ref.getId(), targetUid, title, body, type, System.currentTimeMillis());
        ref.set(notif);
    }

    // Hiển thị thông báo đẩy trên thanh trạng thái Android
    public static void showLocalNotification(Context context, String title, String body) {
        createChannelIfNeeded(context);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        Intent intent = new Intent(context, NotificationsActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, 0, intent,
                PendingIntent.FLAG_ONE_SHOT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notifications)
                .setContentTitle(TextUtils.isEmpty(title) ? "Thông báo DRL" : title)
                .setContentText(body != null ? body : "")
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body != null ? body : ""))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        NotificationManagerCompat.from(context)
                .notify((int) (System.currentTimeMillis() & 0x7fffffff), builder.build());
    }

    // Tạo Kênh thông báo (Notification Channel) trên Android O trở lên
    private static void createChannelIfNeeded(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("Thông báo duyệt minh chứng, khiếu nại và công bố điểm");
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }
}
