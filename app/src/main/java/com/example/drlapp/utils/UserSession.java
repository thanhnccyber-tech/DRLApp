package com.example.drlapp.utils;

import com.example.drlapp.models.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

/** Cache hồ sơ người dùng đang đăng nhập để các màn hình Sinh viên không phải đọc lại Firestore liên tục. */
public final class UserSession {
    private UserSession() {}

    private static User cachedUser;

    public interface Callback {
        void onLoaded(User user);
        void onError(String message);
    }

    public static void clear() {
        cachedUser = null;
    }

    public static void load(Callback callback) {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) {
            callback.onError("Phiên đăng nhập đã hết hạn.");
            return;
        }
        if (cachedUser != null && uid.equals(cachedUser.getUid())) {
            callback.onLoaded(cachedUser);
            return;
        }
        FirebaseFirestore.getInstance().collection(Constants.COL_USERS).document(uid).get()
                .addOnSuccessListener(doc -> {
                    User user = doc.toObject(User.class);
                    if (user == null) {
                        callback.onError("Không tìm thấy hồ sơ người dùng.");
                        return;
                    }
                    user.setUid(uid);
                    cachedUser = user;
                    callback.onLoaded(user);
                })
                .addOnFailureListener(e -> callback.onError("Lỗi tải hồ sơ: " + e.getMessage()));
    }
}
