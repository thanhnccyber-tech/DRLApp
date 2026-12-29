package com.example.drlapp.utils;

// Class chứa các hằng số dùng chung toàn bộ ứng dụng
public final class Constants {
    private Constants() {}

    // Tên các Collection trên Firestore
    public static final String COL_SEMESTERS = "semesters";
    public static final String COL_CRITERIA = "criteria";
    public static final String COL_USERS = "users";
    public static final String COL_EVENTS = "events";
    public static final String COL_REGISTRATIONS = "registrations";
    public static final String COL_EVIDENCES = "evidences";
    public static final String COL_COMPLAINTS = "complaints";
    public static final String COL_CONFIRMATIONS = "score_confirmations";
    public static final String COL_SCORE_SUMMARIES = "score_summaries";
    public static final String COL_NOTIFICATIONS = "notifications";
    public static final String COL_SURVEYS = "surveys";
    public static final String COL_SURVEY_RESPONSES = "survey_responses";

    // Vai trò người dùng
    public static final String ROLE_STUDENT = "STUDENT";
    public static final String ROLE_ORGANIZER = "ORGANIZER";
    public static final String ROLE_ADMIN = "ADMIN";

    // Loại điểm cộng
    public static final String POINT_TYPE_DRL = "DRL";
    public static final String POINT_TYPE_CTXH = "CTXH";

    // Trạng thái sự kiện
    public static final String EVENT_STATUS_OPEN = "OPEN";
    public static final String EVENT_STATUS_CANCELLED = "CANCELLED";
    public static final String EVENT_STATUS_COMPLETED = "COMPLETED";

    // Trạng thái đăng ký/điểm danh
    public static final String REG_STATUS_REGISTERED = "REGISTERED";
    public static final String REG_STATUS_ATTENDED = "ATTENDED";

    // Trạng thái minh chứng ngoài trường
    public static final String EVIDENCE_STATUS_PENDING = "PENDING";
    public static final String EVIDENCE_STATUS_APPROVED = "APPROVED";
    public static final String EVIDENCE_STATUS_REJECTED = "REJECTED";
    public static final String EVIDENCE_PENDING = "PENDING";
    public static final String EVIDENCE_APPROVED = "APPROVED";
    public static final String EVIDENCE_REJECTED = "REJECTED";

    // Trạng thái khiếu nại
    public static final String COMPLAINT_STATUS_PENDING = "PENDING";
    public static final String COMPLAINT_STATUS_ACCEPTED = "ACCEPTED";
    public static final String COMPLAINT_STATUS_REJECTED = "REJECTED";

    // Trạng thái khảo sát
    public static final String SURVEY_STATUS_PENDING = "PENDING";
    public static final String SURVEY_STATUS_APPROVED = "APPROVED";
    public static final String SURVEY_STATUS_REJECTED = "REJECTED";
    public static final String SURVEY_STATUS_CLOSED = "CLOSED";

    // Trạng thái học kỳ
    public static final String SEMESTER_STATUS_OPEN = "OPEN";
    public static final String SEMESTER_STATUS_PROVISIONAL = "PROVISIONAL";
    public static final String SEMESTER_STATUS_FINAL = "FINAL";

    // Mốc điểm yêu cầu
    public static final int CTXH_REQUIRED_POINTS = 60;
    public static final int DRL_MAX_TOTAL = 100;
}
