package com.example.drlapp.utils;

import com.example.drlapp.models.Event;
import com.example.drlapp.models.EventRegistration;
import com.example.drlapp.models.User;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Transaction;

import java.util.HashMap;
import java.util.Map;

/**
 * Các thao tác ghi dữ liệu sự kiện của sinh viên. Mọi thao tác đều dùng Firestore Transaction
 * để kiểm tra điều kiện và cập nhật bộ đếm (registeredCount / attendedCount) nguyên tử,
 * tránh vượt giới hạn chỗ khi nhiều sinh viên đăng ký cùng lúc.
 */
public final class StudentEventService {
    private StudentEventService() {}

    public interface Callback {
        void onSuccess();
        void onFailure(String message);
    }

    public static class AttendResult {
        public String eventId;
        public String eventTitle;
        public String semesterId;
        public String pointType;
        public int points;
    }

    public interface AttendCallback {
        void onSuccess(AttendResult result);
        void onFailure(String message);
    }

    public static String registrationId(String eventId, String studentUid) {
        return eventId + "_" + studentUid;
    }

    // ---------- FR04: Đăng ký ----------
    public static void register(User user, String eventId, Callback callback) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference eventRef = db.collection(Constants.COL_EVENTS).document(eventId);
        DocumentReference regRef = db.collection(Constants.COL_REGISTRATIONS)
                .document(registrationId(eventId, user.getUid()));

        db.<String>runTransaction(tr -> {
            Event ev = tr.get(eventRef).toObject(Event.class);
            if (ev == null) return "Sự kiện không tồn tại.";
            if (!Constants.EVENT_STATUS_OPEN.equals(ev.getStatus())) return "Sự kiện đã hủy hoặc đã kết thúc.";
            if (!EventHelper.isRegistrationOpen(ev, System.currentTimeMillis())) {
                return "Hiện không nằm trong thời gian đăng ký sự kiện.";
            }
            if (tr.get(regRef).exists()) return "Bạn đã đăng ký sự kiện này rồi.";
            if (StudentEventHelper.isFull(ev)) return "Sự kiện đã hết chỗ.";

            Map<String, Object> reg = new HashMap<>();
            reg.put("eventId", eventId);
            reg.put("studentUid", user.getUid());
            reg.put("studentId", user.getStudentId());
            reg.put("fullName", user.getFullName());
            reg.put("className", user.getClassName());
            reg.put("faculty", user.getFaculty());
            reg.put("cohort", user.getCohort());
            reg.put("status", Constants.REG_STATUS_REGISTERED);
            reg.put("registeredAt", System.currentTimeMillis());
            reg.put("attendedAt", 0L);
            reg.put("pointsApproved", false);
            putEventSnapshot(reg, ev);

            tr.set(regRef, reg);
            tr.update(eventRef, "registeredCount", ev.getRegisteredCount() + 1);
            return null;
        }).addOnSuccessListener(error -> {
            if (error == null) callback.onSuccess();
            else callback.onFailure(error);
        }).addOnFailureListener(e -> callback.onFailure("Đăng ký thất bại: " + e.getMessage()));
    }

    // ---------- FR04: Hủy đăng ký ----------
    public static void cancel(User user, String eventId, Callback callback) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference eventRef = db.collection(Constants.COL_EVENTS).document(eventId);
        DocumentReference regRef = db.collection(Constants.COL_REGISTRATIONS)
                .document(registrationId(eventId, user.getUid()));

        db.<String>runTransaction(tr -> {
            Event ev = tr.get(eventRef).toObject(Event.class);
            DocumentSnapshot regSnap = tr.get(regRef);
            if (ev == null) return "Sự kiện không tồn tại.";
            if (!regSnap.exists()) return "Bạn chưa đăng ký sự kiện này.";
            EventRegistration reg = regSnap.toObject(EventRegistration.class);
            if (reg != null && Constants.REG_STATUS_ATTENDED.equals(reg.getStatus())) {
                return "Bạn đã điểm danh nên không thể hủy đăng ký.";
            }
            if (System.currentTimeMillis() >= ev.getStartTime()) {
                return "Sự kiện đã bắt đầu, không thể hủy đăng ký.";
            }
            tr.delete(regRef);
            tr.update(eventRef, "registeredCount", Math.max(0, ev.getRegisteredCount() - 1));
            return null;
        }).addOnSuccessListener(error -> {
            if (error == null) callback.onSuccess();
            else callback.onFailure(error);
        }).addOnFailureListener(e -> callback.onFailure("Hủy đăng ký thất bại: " + e.getMessage()));
    }

    // ---------- FR05: Điểm danh bằng mã QR động ----------
    /**
     * @param rawPayload       nội dung đọc được từ mã QR (hoặc do sinh viên nhập tay)
     * @param expectedEventId  nếu khác null, mã QR bắt buộc thuộc sự kiện này
     */
    public static void attendByQr(User user, String rawPayload, String expectedEventId, AttendCallback callback) {
        String[] parts = rawPayload == null ? new String[0] : rawPayload.trim().split("\\|");
        if (parts.length != 4 || !"DRL".equals(parts[0])) {
            callback.onFailure("Đây không phải mã QR điểm danh của hệ thống.");
            return;
        }
        String eventId = parts[1];
        if (expectedEventId != null && !expectedEventId.equals(eventId)) {
            callback.onFailure("Mã QR không thuộc sự kiện bạn đang chọn.");
            return;
        }
        String payload = rawPayload.trim();

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference eventRef = db.collection(Constants.COL_EVENTS).document(eventId);
        DocumentReference regRef = db.collection(Constants.COL_REGISTRATIONS)
                .document(registrationId(eventId, user.getUid()));

        final AttendResult result = new AttendResult();
        db.<String>runTransaction(tr -> {
            Event ev = tr.get(eventRef).toObject(Event.class);
            DocumentSnapshot regSnap = tr.get(regRef);
            if (ev == null) return "Sự kiện không tồn tại.";

            long now = System.currentTimeMillis();
            String closed = EventHelper.getQrUnavailableReason(ev, now);
            if (closed != null) return closed;

            // Đối chiếu mã QR động: đúng sự kiện, đúng secret, nằm trong cửa sổ thời gian 30 giây
            if (!QrCodeHelper.isValidPayload(payload, eventId, ev.getQrSecret())) {
                return "Mã QR không hợp lệ hoặc đã hết hạn (mã đổi mỗi 30 giây). Hãy quét lại.";
            }
            if (!regSnap.exists()) return "Bạn chưa đăng ký sự kiện này nên không thể điểm danh.";
            EventRegistration reg = regSnap.toObject(EventRegistration.class);
            if (reg != null && Constants.REG_STATUS_ATTENDED.equals(reg.getStatus())) {
                return "Bạn đã điểm danh sự kiện này rồi.";
            }

            Map<String, Object> update = new HashMap<>();
            update.put("status", Constants.REG_STATUS_ATTENDED);
            update.put("attendedAt", now);
            putEventSnapshot(update, ev);
            tr.update(regRef, update);
            tr.update(eventRef, "attendedCount", ev.getAttendedCount() + 1);

            result.eventId = eventId;
            result.eventTitle = ev.getTitle();
            result.semesterId = ev.getSemesterId();
            result.pointType = ev.getPointType();
            result.points = ev.getPoints();
            return null;
        }).addOnSuccessListener(error -> {
            if (error == null) callback.onSuccess(result);
            else callback.onFailure(error);
        }).addOnFailureListener(e -> callback.onFailure("Điểm danh thất bại: " + e.getMessage()));
    }

    private static void putEventSnapshot(Map<String, Object> map, Event ev) {
        map.put("eventTitle", ev.getTitle());
        map.put("semesterId", ev.getSemesterId());
        map.put("pointType", ev.getPointType());
        map.put("criterionId", ev.getCriterionId());
        map.put("criterionName", ev.getCriterionName());
        map.put("points", ev.getPoints());
    }
}
