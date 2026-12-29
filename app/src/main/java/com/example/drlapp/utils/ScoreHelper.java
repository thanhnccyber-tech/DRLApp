package com.example.drlapp.utils;

import com.example.drlapp.models.Criterion;
import com.example.drlapp.models.Evidence;
import com.example.drlapp.models.EventRegistration;
import com.example.drlapp.models.Semester;
import com.example.drlapp.models.SurveyResponse;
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

// Class bổ trợ tính toán và đồng bộ điểm ĐRL & CTXH của sinh viên
public final class ScoreHelper {
    private ScoreHelper() {}

    // Model dữ liệu điểm số từ 1 nguồn
    public static class Item {
        public String title;
        public String source;       // "Sự kiện", "Minh chứng" hoặc "Khảo sát"
        public String pointType;
        public String criterionId;
        public String criterionName;
        public long time;
        public int points;
    }

    // Kết quả tổng hợp điểm số
    public static class Result {
        public Semester semester;
        public final List<Criterion> criteria = new ArrayList<>();
        public final Map<String, Integer> rawByCriterion = new HashMap<>();
        public final Map<String, Integer> scoreByCriterion = new HashMap<>();
        public final List<Item> drlItems = new ArrayList<>();
        public final List<Item> ctxhItems = new ArrayList<>();
        public int drlTotal;
        public int ctxhTotal;
        public com.google.android.gms.tasks.Task<Void> syncTask;
    }

    // Callback kết quả tải bảng điểm
    public interface Callback {
        void onResult(Result result);
        void onError(String message);
    }

    // Tải dữ liệu và tính toán điểm ĐRL/CTXH của sinh viên
    public static void load(String studentUid, Semester semester, Callback callback) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        com.google.android.gms.tasks.Task<QuerySnapshot> criteriaTask = semester != null
                ? db.collection(Constants.COL_CRITERIA).whereEqualTo("semesterId", semester.getId()).get()
                : Tasks.<QuerySnapshot>forResult(null);
        com.google.android.gms.tasks.Task<QuerySnapshot> regTask = db.collection(Constants.COL_REGISTRATIONS)
                .whereEqualTo("studentUid", studentUid).get();
        com.google.android.gms.tasks.Task<QuerySnapshot> evTask = db.collection(Constants.COL_EVIDENCES)
                .whereEqualTo("studentUid", studentUid).get();
        com.google.android.gms.tasks.Task<QuerySnapshot> surveyTask = db.collection(Constants.COL_SURVEY_RESPONSES)
                .whereEqualTo("studentUid", studentUid).get();

        Tasks.whenAllSuccess(criteriaTask, regTask, evTask, surveyTask)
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

                    QuerySnapshot surveySnap = (QuerySnapshot) list.get(3);
                    if (surveySnap != null) {
                        for (DocumentSnapshot doc : surveySnap.getDocuments()) {
                            try {
                                SurveyResponse resp = doc.toObject(SurveyResponse.class);
                                if (resp == null) continue;
                                Item item = new Item();
                                item.title = resp.getSurveyTitle() != null ? resp.getSurveyTitle() : "Khảo sát";
                                item.source = "Khảo sát";
                                item.pointType = resp.getPointType();
                                item.criterionId = resp.getCriterionId();
                                item.criterionName = resp.getCriterionName() != null ? resp.getCriterionName() : "Khảo sát cộng điểm";
                                item.time = resp.getSubmittedAt();
                                item.points = resp.getPointsAwarded();
                                addItem(r, item, resp.getSemesterId(), semesterId);
                            } catch (Exception e) {
                                // Bỏ qua nếu document bị lỗi định dạng
                                e.printStackTrace();
                            }
                        }
                    }

                    computeTotals(r);
                    r.drlItems.sort((a, b) -> Long.compare(b.time, a.time));
                    r.ctxhItems.sort((a, b) -> Long.compare(b.time, a.time));
                    callback.onResult(r);
                })
                .addOnFailureListener(e -> callback.onError("Lỗi tải bảng điểm: " + e.getMessage()));
    }

    // Phân loại điểm ĐRL/CTXH
    private static void addItem(Result r, Item item, String itemSemesterId, String semesterId) {
        if (Constants.POINT_TYPE_CTXH.equals(item.pointType)) {
            r.ctxhItems.add(item);
        } else if (Constants.POINT_TYPE_DRL.equals(item.pointType)
                && semesterId != null && semesterId.equals(itemSemesterId)) {
            r.drlItems.add(item);
        }
    }

    // Tính tổng điểm và chặn trần tiêu chí ĐRL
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

    // Xếp loại dựa trên tổng điểm ĐRL
    public static String grade(int total) {
        if (total >= 90) return "Xuất sắc";
        if (total >= 80) return "Tốt";
        if (total >= 65) return "Khá";
        if (total >= 50) return "Trung bình";
        if (total >= 35) return "Yếu";
        return "Kém";
    }

    // Ghi tổng điểm vào Firestore để phục vụ bảng xếp hạng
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

    // Tính điểm và đồng bộ ngay lên Firestore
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

    // Chuỗi an toàn
    private static String safe(String s) {
        return s != null ? s : "";
    }
}
