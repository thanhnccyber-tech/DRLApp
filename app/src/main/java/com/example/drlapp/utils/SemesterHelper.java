package com.example.drlapp.utils;

import com.example.drlapp.models.Semester;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

// Class bổ trợ tải và chọn học kỳ
public final class SemesterHelper {
    private SemesterHelper() {}

    // Callback danh sách học kỳ
    public interface Callback {
        void onLoaded(List<Semester> semesters);
        void onError(String message);
    }

    // Tải tất cả học kỳ từ Firestore và sắp xếp
    public static void loadAll(Callback callback) {
        FirebaseFirestore.getInstance().collection(Constants.COL_SEMESTERS).get()
                .addOnSuccessListener(query -> {
                    List<Semester> list = new ArrayList<>();
                    for (DocumentSnapshot doc : query.getDocuments()) {
                        Semester s = doc.toObject(Semester.class);
                        if (s != null) {
                            s.setId(doc.getId());
                            list.add(s);
                        }
                    }
                    list.sort((a, b) -> {
                        if (a.isActive() != b.isActive()) return a.isActive() ? -1 : 1;
                        int byYear = safe(b.getSchoolYear()).compareTo(safe(a.getSchoolYear()));
                        if (byYear != 0) return byYear;
                        return safe(b.getName()).compareTo(safe(a.getName()));
                    });
                    callback.onLoaded(list);
                })
                .addOnFailureListener(e -> callback.onError("Lỗi tải học kỳ: " + e.getMessage()));
    }

    // Chọn học kỳ mặc định (Ưu tiên học kỳ Active)
    public static Semester pickDefault(List<Semester> semesters) {
        for (Semester s : semesters) {
            if (s.isActive()) return s;
        }
        return semesters.isEmpty() ? null : semesters.get(0);
    }

    // Nhãn hiển thị trạng thái học kỳ
    public static String statusLabel(Semester s) {
        if (s == null) return "--";
        switch (s.getStatus()) {
            case Constants.SEMESTER_STATUS_PROVISIONAL:
                return "Công bố dự kiến";
            case Constants.SEMESTER_STATUS_FINAL:
                return "Đã công bố chính thức";
            default:
                return "Đang tích lũy điểm";
        }
    }

    // Chuỗi an toàn
    private static String safe(String s) {
        return s != null ? s : "";
    }
}
