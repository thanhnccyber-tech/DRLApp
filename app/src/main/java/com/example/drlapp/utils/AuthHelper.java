package com.example.drlapp.utils;

import android.app.Activity;
import android.content.Intent;

import com.example.drlapp.models.User;
import com.example.drlapp.ui.admin.AdminMainActivity;
import com.example.drlapp.ui.organizer.OrganizerMainActivity;
import com.example.drlapp.ui.student.StudentMainActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

// Class bổ trợ xác thực và phân quyền điều hướng người dùng
public final class AuthHelper {
    private AuthHelper() {}

    // Interface callback điều hướng
    public interface OnRouteCallback {
        void onError(String message);
    }

    // Tải thông tin hồ sơ và điều hướng theo vai trò (Role)
    public static void fetchUserAndRoute(Activity activity, String uid, OnRouteCallback callback) {
        FirebaseFirestore.getInstance()
                .collection(Constants.COL_USERS)
                .document(uid)
                .get()
                .addOnSuccessListener(doc -> {
                    User user = doc.toObject(User.class);
                    if (user == null || user.getRole() == null) {
                        FirebaseAuth.getInstance().signOut();
                        callback.onError("Không tìm thấy hồ sơ người dùng trên hệ thống.");
                        return;
                    }
                    if (!user.isActive()) {
                        FirebaseAuth.getInstance().signOut();
                        callback.onError("Tài khoản của bạn đã bị khóa.");
                        return;
                    }
                    navigateByRole(activity, user.getRole());
                })
                .addOnFailureListener(e -> callback.onError("Lỗi kết nối dữ liệu: " + e.getMessage()));
    }

    // Chuyển hướng màn hình theo vai trò (Admin / Organizer / Student)
    private static void navigateByRole(Activity activity, String role) {
        Class<?> targetActivity;
        switch (role) {
            case Constants.ROLE_ADMIN:
                targetActivity = AdminMainActivity.class;
                break;
            case Constants.ROLE_ORGANIZER:
                targetActivity = OrganizerMainActivity.class;
                break;
            case Constants.ROLE_STUDENT:
            default:
                targetActivity = StudentMainActivity.class;
                break;
        }
        Intent intent = new Intent(activity, targetActivity);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(intent);
        activity.finish();
    }

    // Đăng xuất khỏi ứng dụng
    public static void logout(Activity activity) {
        UserSession.clear();
        FirebaseAuth.getInstance().signOut();
        Intent intent = new Intent(activity, com.example.drlapp.ui.common.LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(intent);
        activity.finish();
    }
}
