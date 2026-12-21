package com.example.drlapp.utils;

import androidx.annotation.NonNull;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

// Service nhận thông báo đẩy ngầm từ Firebase Cloud Messaging (FCM)
public class MyFirebaseMessagingService extends FirebaseMessagingService {

    // Cập nhật token FCM khi có mới
    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        NotificationHelper.saveTokenForCurrentUser(token);
    }

    // Nhận thông báo và hiển thị lên thanh trạng thái
    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        super.onMessageReceived(message);

        String title = "Thông báo DRL";
        String body = "";

        if (message.getNotification() != null) {
            if (message.getNotification().getTitle() != null) {
                title = message.getNotification().getTitle();
            }
            if (message.getNotification().getBody() != null) {
                body = message.getNotification().getBody();
            }
        } else if (!message.getData().isEmpty()) {
            if (message.getData().get("title") != null) title = message.getData().get("title");
            if (message.getData().get("body") != null) body = message.getData().get("body");
        }

        NotificationHelper.showLocalNotification(getApplicationContext(), title, body);
    }
}
