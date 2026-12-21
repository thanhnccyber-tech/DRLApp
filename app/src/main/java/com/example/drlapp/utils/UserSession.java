package com.example.drlapp.utils;

import com.example.drlapp.models.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

// Class quản lý bộ nhớ đệm (Cache) thông tin tài khoản người dùng đang đăng nhập
public final class UserSession {
    private UserSession() {}

    private static User cachedUser;

    // Callback tải thông tin người dùng
    public interface Callback {
        void onLoaded(User user);
        void onError(String message);
    }

    // Xóa bộ nhớ đệm khi đăng xuất
    public static void clear() {
        cachedUser = null;
    }

    // Tải thông tin người dùng (Lấy từ bộ nhớ đệm nếu có)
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
