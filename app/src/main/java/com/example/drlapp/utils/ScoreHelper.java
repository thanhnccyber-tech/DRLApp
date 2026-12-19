package com.example.drlapp.utils;

import com.example.drlapp.models.Criterion;
import com.example.drlapp.models.Evidence;
import com.example.drlapp.models.EventRegistration;
import com.example.drlapp.models.Semester;
import com.example.drlapp.models.User;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.SetOptions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Tính điểm của sinh viên từ dữ liệu thực trên Firestore:
 *  - registrations có status = ATTENDED (quét QR / điểm danh thủ công)
 *  - evidences có status = APPROVED (điểm do người duyệt chấm trong trường "points")
 * Điểm mỗi tiêu chí ĐRL bị chặn trần theo Criterion.maxScore.
 */
public final class ScoreHelper {
    private ScoreHelper() {}

    public static class Item {
        public String title;
        public String source;       // "Sự kiện" hoặc "Minh chứng"
        public String pointType;
        public String criterionId;
        public String criterionName;
        public long time;
        public int points;
    }

    public static class Result {
        public Semester semester;
        public final List<Criterion> criteria = new ArrayList<>();
        public final Map<String, Integer> rawByCriterion = new HashMap<>();
        public final Map<String, Integer> scoreByCriterion = new HashMap<>();
        public final List<Item> drlItems = new ArrayList<>();
        public final List<Item> ctxhItems = new ArrayList<>(); // CTXH tích lũy mọi học kỳ
        public int drlTotal;
        public int ctxhTotal;
        /** Task ghi score_summaries (null nếu không đồng bộ); màn Xếp hạng chờ task này để thấy điểm mới nhất. */
        public com.google.android.gms.tasks.Task<Void> syncTask;
    }

    public interface Callback {
        void onResult(Result result);
        void onError(String message);
    }

    public static void load(String studentUid, Semester semester, Callback callback) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        com.google.android.gms.tasks.Task<QuerySnapshot> criteriaTask = semester != null
                ? db.collection(Constants.COL_CRITERIA).whereEqualTo("semesterId", semester.getId()).get()
                : Tasks.<QuerySnapshot>forResult(null);
        com.google.android.gms.tasks.Task<QuerySnapshot> regTask = db.collection(Constants.COL_REGISTRATIONS)
                .whereEqualTo("studentUid", studentUid).get();
        com.google.android.gms.tasks.Task<QuerySnapshot> evTask = db.collection(Constants.COL_EVIDENCES)
                .whereEqualTo("studentUid", studentUid).get();

        Tasks.whenAllSuccess(criteriaTask, regTask, evTask)
                .addOnSuccessListener(list -> {
                    Result r = new Result();
                    r.semester = semester;
                    String semesterId = semester != null ? semester.getId() : null;

                    QuerySnapshot criteriaSnap = (QuerySnapshot) list.get(0);
                    if (criteriaSnap != null) {
                        for (DocumentSnapshot doc : criteriaSnap.getDocuments()) {
                            Criterion c = doc.toObject(Criterion.class);
                            if (c != null) {
                                c.setId(doc.getId());
                                r.criteria.add(c);
                            }
                        }
                        r.criteria.sort((a, b) -> safe(a.getCode()).compareToIgnoreCase(safe(b.getCode())));
                    }

                    QuerySnapshot regSnap = (QuerySnapshot) list.get(1);
                    for (DocumentSnapshot doc : regSnap.getDocuments()) {
                        EventRegistration reg = doc.toObject(EventRegistration.class);
                        if (reg == null || !Constants.REG_STATUS_ATTENDED.equals(reg.getStatus())
                                || !reg.isPointsApproved()) continue;
                        Item item = new Item();
                        item.title = reg.getEventTitle() != null ? reg.getEventTitle() : "Sự kiện";
                        item.source = "Sự kiện";
                        item.pointType = reg.getPointType();
                        item.criterionId = reg.getCriterionId();
                        item.criterionName = reg.getCriterionName();
                        item.time = reg.getAttendedAt();
                        item.points = reg.getPoints();
                        addItem(r, item, reg.getSemesterId(), semesterId);
                    }

                    QuerySnapshot evSnap = (QuerySnapshot) list.get(2);
                    for (DocumentSnapshot doc : evSnap.getDocuments()) {
                        Evidence ev = doc.toObject(Evidence.class);
                        if (ev == null || !Constants.EVIDENCE_STATUS_APPROVED.equals(ev.getStatus())) continue;
                        Item item = new Item();
                        item.title = ev.getTitle() != null ? ev.getTitle() : "Minh chứng";
                        item.source = "Minh chứng";
                        item.pointType = ev.getPointType();
                        item.criterionId = ev.getCriterionId();
                        item.criterionName = ev.getCriterionName();
                        item.time = ev.getReviewedAt() > 0 ? ev.getReviewedAt() : ev.getActivityTime();
                        item.points = ev.getPoints();
                        addItem(r, item, ev.getSemesterId(), semesterId);
                    }

                    computeTotals(r);
                    r.drlItems.sort((a, b) -> Long.compare(b.time, a.time));
                    r.ctxhItems.sort((a, b) -> Long.compare(b.time, a.time));
                    callback.onResult(r);
                })
                .addOnFailureListener(e -> callback.onError("Lỗi tải bảng điểm: " + e.getMessage()));
    }

    private static void addItem(Result r, Item item, String itemSemesterId, String semesterId) {
        if (Constants.POINT_TYPE_CTXH.equals(item.pointType)) {
            r.ctxhItems.add(item);
        } else if (Constants.POINT_TYPE_DRL.equals(item.pointType)
                && semesterId != null && semesterId.equals(itemSemesterId)) {
            r.drlItems.add(item);
        }
    }

    private static void computeTotals(Result r) {
        for (Item item : r.drlItems) {
            if (item.criterionId == null) continue;
            Integer old = r.rawByCriterion.get(item.criterionId);
            r.rawByCriterion.put(item.criterionId, (old != null ? old : 0) + item.points);
        }
        int total = 0;
        for (Criterion c : r.criteria) {
            Integer raw = r.rawByCriterion.get(c.getId());
            int score = Math.min(raw != null ? raw : 0, c.getMaxScore());
            r.scoreByCriterion.put(c.getId(), score);
            total += score;
        }
        r.drlTotal = Math.min(total, Constants.DRL_MAX_TOTAL);

        int ctxh = 0;
        for (Item item : r.ctxhItems) ctxh += item.points;
        r.ctxhTotal = ctxh;
    }

    public static String grade(int total) {
        if (total >= 90) return "Xuất sắc";
        if (total >= 80) return "Tốt";
        if (total >= 65) return "Khá";
        if (total >= 50) return "Trung bình";
        if (total >= 35) return "Yếu";
        return "Kém";
    }

    /** Ghi tổng điểm vào score_summaries/{semesterId}_{uid} để phục vụ bảng xếp hạng. */
    public static com.google.android.gms.tasks.Task<Void> syncSummary(User user, String semesterId, int drlTotal, int ctxhTotal) {
        if (user == null || user.getUid() == null || semesterId == null) return null;
        Map<String, Object> data = new HashMap<>();
        data.put("semesterId", semesterId);
        data.put("studentUid", user.getUid());
        data.put("studentId", user.getStudentId());
        data.put("fullName", user.getFullName());
        data.put("className", user.getClassName());
        data.put("faculty", user.getFaculty());
        data.put("drlTotal", drlTotal);
        data.put("ctxhTotal", ctxhTotal);
        data.put("updatedAt", System.currentTimeMillis());
        return FirebaseFirestore.getInstance().collection(Constants.COL_SCORE_SUMMARIES)
                .document(semesterId + "_" + user.getUid())
                .set(data, SetOptions.merge());
    }

    /** Tính điểm rồi đồng bộ summary; Thành viên 3 có thể gọi hàm này sau khi duyệt minh chứng/khiếu nại. */
    public static void loadAndSync(User user, Semester semester, Callback callback) {
        load(user.getUid(), semester, new Callback() {
            @Override
            public void onResult(Result result) {
                if (semester != null) {
                    result.syncTask = syncSummary(user, semester.getId(), result.drlTotal, result.ctxhTotal);
                }
                callback.onResult(result);
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }

    private static String safe(String s) {
        return s != null ? s : "";
    }
}
