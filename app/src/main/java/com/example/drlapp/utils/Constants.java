package com.example.drlapp.utils;

public final class Constants {
    private Constants() {}

    public static final String COL_SEMESTERS = "semesters";
    public static final String COL_CRITERIA = "criteria";
    public static final String COL_USERS = "users";
    public static final String COL_EVENTS = "events";
    public static final String COL_REGISTRATIONS = "registrations";
    public static final String COL_EVIDENCES = "evidences";                 // Minh chứng ngoài trường (FR06)
    public static final String COL_COMPLAINTS = "complaints";               // Khiếu nại điểm (FR08)
    public static final String COL_CONFIRMATIONS = "score_confirmations";   // Xác nhận bảng điểm (FR08)
    public static final String COL_SCORE_SUMMARIES = "score_summaries";     // Tổng điểm từng SV/học kỳ, phục vụ xếp hạng (FR09)

    public static final String ROLE_STUDENT = "STUDENT";
    public static final String ROLE_ORGANIZER = "ORGANIZER";
    public static final String ROLE_ADMIN = "ADMIN";

    public static final String POINT_TYPE_DRL = "DRL";
    public static final String POINT_TYPE_CTXH = "CTXH";

    public static final String EVENT_STATUS_OPEN = "OPEN";
    public static final String EVENT_STATUS_CANCELLED = "CANCELLED";
    public static final String EVENT_STATUS_COMPLETED = "COMPLETED";

    public static final String REG_STATUS_REGISTERED = "REGISTERED";
    public static final String REG_STATUS_ATTENDED = "ATTENDED";

    public static final String EVIDENCE_STATUS_PENDING = "PENDING";
    public static final String EVIDENCE_STATUS_APPROVED = "APPROVED";
    public static final String EVIDENCE_STATUS_REJECTED = "REJECTED";

    public static final String COMPLAINT_STATUS_PENDING = "PENDING";
    public static final String COMPLAINT_STATUS_ACCEPTED = "ACCEPTED";
    public static final String COMPLAINT_STATUS_REJECTED = "REJECTED";

    // Trạng thái bảng điểm của học kỳ: OPEN -> PROVISIONAL (công bố dự kiến) -> FINAL (công bố chính thức)
    public static final String SEMESTER_STATUS_OPEN = "OPEN";
    public static final String SEMESTER_STATUS_PROVISIONAL = "PROVISIONAL";
    public static final String SEMESTER_STATUS_FINAL = "FINAL";

    public static final int CTXH_REQUIRED_POINTS = 60;
    public static final int DRL_MAX_TOTAL = 100;
    public static final String COL_NOTIFICATIONS = "notifications";         // Trung tâm thông báo (FR03)
    public static final String EVIDENCE_PENDING = "PENDING";
    public static final String EVIDENCE_APPROVED = "APPROVED";
    public static final String EVIDENCE_REJECTED = "REJECTED";
}
